package cn.vintage.goods.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.dao.bo.*;
import cn.vintage.goods.mapper.jpa.ProductPoMapper;
import cn.vintage.goods.mapper.mongo.ProductDetailPoMapper;
import cn.vintage.goods.mapper.po.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.*;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class ProductDao {
    private final ProductPoMapper products;
    private final ProductDetailPoMapper documents;
    private final GoodsCache cache;
    private final ProductBloomFilter bloom;
    private final StringRedisTemplate redis;
    private static final DefaultRedisScript<Long> VIEW = new DefaultRedisScript<>(
            "redis.call('SETNX', KEYS[1], ARGV[1]); return redis.call('INCR', KEYS[1])", Long.class);

    private BusinessException missing() {
        return new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "商品不存在");
    }

    private Product domain(ProductPo po) {
        Product product = new Product();
        BeanUtils.copyProperties(po, product);
        return product;
    }

    public Product current(Long id) {
        return domain(products.findById(id).filter(p -> !p.isDeleted()).orElseThrow(this::missing));
    }

    public Product cached(Long id) {
        if (!bloom.mightContain(id)) throw missing();
        return cache.get("P" + id, Product.class, () -> current(id));
    }

    public Product lock(Long id) {
        return domain(products.lock(id).orElseThrow(this::missing));
    }

    public Product lockIncludingDeleted(Long id) {
        return domain(products.lockIncludingDeleted(id).orElseThrow(this::missing));
    }

    public void save(Product product, UserDto actor) {
        boolean fresh = product.getId() == null;
        ProductPo po = fresh ? new ProductPo() : products.findById(product.getId()).orElseThrow(this::missing);
        BeanUtils.copyProperties(product, po);
        if (fresh) {
            po.setCreatorId(actor.getId());
            po.setCreatorName(actor.getName());
        }
        if (actor != null) {
            po.setModifierId(actor.getId());
            po.setModifierName(actor.getName());
        }
        products.saveAndFlush(po);
        product.setId(po.getId());
        if (fresh) bloom.add(po.getId()); // 回滚最多产生一次布隆假阳性。
        cache.invalidate("P" + po.getId());
    }

    public Optional<ProductDetail> detail(Product product) {
        if (product.getObjectId() == null) return Optional.of(new ProductDetail(null, List.of(), "", Map.of()));
        return documents.findById(product.getObjectId())
                .map(po -> new ProductDetail(po.id(), po.images(), po.description(), po.extraAttrs()));
    }

    public void replaceDetail(Product product, ProductDetail detail) {
        String previous = product.getObjectId();
        var doc = documents.insert(new ProductDetailPo(UUID.randomUUID().toString(), detail.images(),
                detail.description(), detail.extraAttrs()));
        product.setObjectId(doc.id());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) documents.deleteById(doc.id());
                if (status == STATUS_COMMITTED && previous != null) documents.deleteById(previous);
            }
        });
    }

    public void discardDetail(Product product) {
        String id = product.getObjectId();
        if (id != null) GoodsCache.afterCommit(() -> documents.deleteById(id));
    }

    public long view(Product product) {
        return redis.execute(VIEW, List.of("P_VIEWS:" + product.getId()), String.valueOf(product.getViews()));
    }

    public List<Product> search(Long seller, Long category, String keyword, Long min, Long max,
                                Integer condition, Integer delivery, boolean publicOnly, Pageable page) {
        return products.findAll((root, query, cb) -> {
            List<Predicate> terms = new ArrayList<>();
            terms.add(cb.isFalse(root.get("deleted")));
            if (publicOnly) terms.add(cb.equal(root.get("status"), Product.ONSHELF));
            if (seller != null) terms.add(cb.equal(root.get("sellerId"), seller));
            if (category != null) {
                var children = query.subquery(Long.class);
                var c = children.from(CategoryPo.class);
                children.select(c.get("id")).where(cb.equal(c.get("pid"), category), cb.equal(c.get("deleted"), 0));
                terms.add(cb.or(cb.equal(root.get("categoryId"), category), root.get("categoryId").in(children)));
            }
            if (keyword != null && !keyword.isBlank()) terms.add(cb.gt(cb.locate(root.get("title"), keyword.strip()), 0));
            if (min != null) terms.add(cb.ge(root.get("price"), min));
            if (max != null) terms.add(cb.le(root.get("price"), max));
            if (condition != null) terms.add(cb.equal(root.get("conditionLevel"), condition));
            if (delivery != null) terms.add(root.get("deliveryType").in(delivery, 3));
            return cb.and(terms.toArray(Predicate[]::new));
        }, page).map(this::domain).getContent();
    }
}
