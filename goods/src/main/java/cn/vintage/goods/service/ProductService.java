package cn.vintage.goods.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.*;
import cn.vintage.core.model.dto.*;
import cn.vintage.goods.controller.vo.*;
import cn.vintage.goods.dao.*;
import cn.vintage.goods.dao.bo.*;
import cn.vintage.goods.dao.openfeign.RegionDao;
import cn.vintage.goods.dao.openfeign.UserDao;
import cn.vintage.goods.service.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductDao products;
    private final CategoryDao categories;
    private final UserDao users;
    private final RegionDao regions;
    private final FootprintDao footprints;

    private <T> T data(InternalReturnObject<T> reply) {
        if (reply == null || reply.getErrno() == null) throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR);
        if (reply.getErrno() != 0) {
            var code = ReturnNo.getByCode(reply.getErrno());
            throw new BusinessException(code == null ? ReturnNo.INTERNAL_SERVER_ERR : code, reply.getErrmsg());
        }
        if (reply.getData() == null) throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST);
        return reply.getData();
    }

    @Transactional
    public SimpleProductDto publish(ProductVo vo, UserDto actor) {
        if (vo.regionId() != null) data(regions.findById(vo.regionId()));
        categories.requireLeaf(vo.categoryId());
        Product p = new Product();
        p.setSellerId(actor.getId());
        p.setStatus(Product.ONSHELF);
        p.setViews(0);
        p.edit(actor, new ProductModVo(vo.categoryId(), vo.title(), vo.price(), vo.originalPrice(), vo.conditionLevel(),
                vo.deliveryType(), vo.freightFee() == null ? 0L : vo.freightFee(), vo.place(), vo.regionId(),
                vo.images(), vo.description(), vo.extraAttrs()));
        products.replaceDetail(p, new ProductDetail(null, vo.images(), vo.description(), vo.extraAttrs() == null ? Map.of() : vo.extraAttrs()));
        products.save(p, actor);
        return p.summary();
    }

    @Transactional
    public void edit(Long id, ProductModVo vo, UserDto actor) {
        var p = products.lock(id);
        p.edit(actor, vo);
        if (vo.categoryId() != null) categories.requireLeaf(vo.categoryId());
        if (vo.regionId() != null) data(regions.findById(vo.regionId()));
        if (vo.images() != null || vo.description() != null || vo.extraAttrs() != null) {
            var old = products.detail(p).orElseThrow(this::missingDetail);
            products.replaceDetail(p, new ProductDetail(null, vo.images() == null ? old.images() : vo.images(),
                    vo.description() == null ? old.description() : vo.description(),
                    vo.extraAttrs() == null ? old.extraAttrs() : vo.extraAttrs()));
        }
        products.save(p, actor);
    }

    @Transactional
    public void shelf(Long id, boolean on, UserDto actor) {
        var p = products.lock(id);
        p.shelf(actor, on);
        products.save(p, actor);
    }

    @Transactional
    public void delete(Long id, UserDto actor) {
        var p = products.lock(id);
        p.delete(actor);
        products.save(p, actor);
        products.discardDetail(p);
    }

    @Transactional
    public void ban(Long id, UserDto admin) {
        var p = products.lock(id);
        p.ban();
        products.save(p, admin);
    }

    public SimpleProductDto internal(Long id) { return products.current(id).summary(); }

    public ProductDetailDto detail(Long id, Long viewer) {
        var p = products.cached(id);
        checkVisible(p, viewer);
        var detail = products.detail(p);
        if (detail.isEmpty()) {
            // 并发编辑可能刚刚替换了文档指针，重新读取商品及其可见状态。
            p = products.current(id);
            checkVisible(p, viewer);
            detail = products.detail(p);
        }
        ProductDetail document = detail.orElseThrow(this::missingDetail);
        var seller = data(users.findById(p.getSellerId()));
        if (viewer != null) footprints.visit(viewer, id);
        return new ProductDetailDto(p.summary(), seller, p.getOriginalPrice(), p.getPlace(), p.getRegionId(), products.view(p), document);
    }

    private BusinessException missingDetail() {
        return new BusinessException(ReturnNo.INTERNAL_SERVER_ERR, "商品详情文档缺失");
    }

    private void checkVisible(Product p, Long viewer) {
        if (p.getStatus() != Product.ONSHELF && p.getStatus() != Product.SOLD && !p.getSellerId().equals(viewer)) {
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "商品未公开");
        }
    }

    public PageDto<SimpleProductDto> list(Long seller, Long category, String keyword, Long min, Long max,
                                          Integer condition, Integer delivery, String sort, int page, int size, boolean onlyPublic) {
        if ((min != null && min < 0) || (max != null && max < 0) || (min != null && max != null && min > max)) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "价格区间无效");
        }
        Sort order = switch (sort) {
            case "priceAsc" -> Sort.by("price").ascending();
            case "priceDesc" -> Sort.by("price").descending();
            case "newest" -> Sort.unsorted();
            default -> throw new BusinessException(ReturnNo.FIELD_NOTVALID, "未知排序方式");
        };
        var request = PageRequest.of(page - 1, size, order.and(Sort.by("id").descending()));
        var items = products.search(seller, category, keyword, min, max, condition, delivery, onlyPublic, request);
        return new PageDto<>(items.stream().map(Product::summary).toList(), page, size);
    }
}
