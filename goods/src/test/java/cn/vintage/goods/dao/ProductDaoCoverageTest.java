package cn.vintage.goods.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.dao.bo.Product;
import cn.vintage.goods.dao.bo.ProductDetail;
import cn.vintage.goods.mapper.jpa.ProductPoMapper;
import cn.vintage.goods.mapper.mongo.ProductDetailPoMapper;
import cn.vintage.goods.mapper.po.ProductDetailPo;
import cn.vintage.goods.mapper.po.ProductPo;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductDaoCoverageTest {
    private final ProductPoMapper products = mock(ProductPoMapper.class);
    private final ProductDetailPoMapper documents = mock(ProductDetailPoMapper.class);
    private final GoodsCache cache = mock(GoodsCache.class);
    private final ProductBloomFilter bloom = mock(ProductBloomFilter.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final ProductDao dao = new ProductDao(products, documents, cache, bloom, redis);
    private final UserDto actor = new UserDto(9L, "seller", 0);

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private ProductPo po(long id) {
        var po = new ProductPo();
        po.setId(id);
        po.setSellerId(9L);
        po.setCategoryId(101L);
        po.setTitle("教材" + id);
        po.setPrice(500L);
        po.setStatus(Product.ONSHELF);
        return po;
    }

    @Test
    void currentLockAndLockIncludingDeletedCoverMissingAndExisting() {
        when(products.findById(1L)).thenReturn(Optional.empty());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.current(1L)).getErrno());

        var deleted = po(2L);
        deleted.setDeleted(true);
        when(products.findById(2L)).thenReturn(Optional.of(deleted));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.current(2L)).getErrno());

        when(products.findById(3L)).thenReturn(Optional.of(po(3L)));
        assertEquals("教材3", dao.current(3L).getTitle());

        when(products.lock(4L)).thenReturn(Optional.empty());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.lock(4L)).getErrno());
        when(products.lock(5L)).thenReturn(Optional.of(po(5L)));
        assertEquals(5L, dao.lock(5L).getId());

        when(products.lockIncludingDeleted(6L)).thenReturn(Optional.empty());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.lockIncludingDeleted(6L)).getErrno());
        when(products.lockIncludingDeleted(7L)).thenReturn(Optional.of(po(7L)));
        assertEquals(7L, dao.lockIncludingDeleted(7L).getId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void cachedRejectsBloomMissAndLoadsThroughCacheOnHit() {
        when(bloom.mightContain(7L)).thenReturn(false);
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.cached(7L)).getErrno());
        verifyNoInteractions(cache);

        when(bloom.mightContain(8L)).thenReturn(true);
        when(products.findById(8L)).thenReturn(Optional.of(po(8L)));
        when(cache.get(eq("P8"), eq(Product.class), any())).thenAnswer(inv -> {
            Supplier<Product> loader = inv.getArgument(2);
            return loader.get();
        });
        assertEquals("教材8", dao.cached(8L).getTitle());
    }

    @Test
    void saveFreshProductStampsAuditAndRegistersInBloom() {
        var product = new Product();
        product.setTitle("新教材");
        product.setSellerId(9L);
        product.setStatus(Product.ONSHELF);
        when(products.saveAndFlush(any(ProductPo.class))).thenAnswer(inv -> {
            ProductPo saved = inv.getArgument(0);
            saved.setId(21L);
            return saved;
        });

        dao.save(product, actor);

        assertEquals(21L, product.getId());
        var captor = ArgumentCaptor.forClass(ProductPo.class);
        verify(products).saveAndFlush(captor.capture());
        var saved = captor.getValue();
        assertEquals("新教材", saved.getTitle());
        assertEquals(actor.getId(), saved.getCreatorId());
        assertEquals(actor.getName(), saved.getCreatorName());
        assertEquals(actor.getId(), saved.getModifierId());
        verify(bloom).add(21L);
        verify(cache).invalidate("P21");
    }

    @Test
    void saveExistingProductUpdatesModifierAndRejectsMissingRow() {
        var product = new Product();
        product.setId(22L);
        product.setTitle("更新标题");
        var existing = po(22L);
        existing.setCreatorId(1L);
        when(products.findById(22L)).thenReturn(Optional.of(existing));
        when(products.saveAndFlush(existing)).thenReturn(existing);

        dao.save(product, actor);

        assertEquals("更新标题", existing.getTitle());
        assertEquals(1L, existing.getCreatorId());
        assertEquals(actor.getId(), existing.getModifierId());
        verify(bloom, never()).add(anyLong());
        verify(cache).invalidate("P22");

        dao.save(product, null);
        verify(products, times(2)).saveAndFlush(existing);

        var ghost = new Product();
        ghost.setId(99L);
        when(products.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.save(ghost, actor)).getErrno());
    }

    @Test
    void detailReturnsBlankDetailWhenNoObjectIdAndMapsDocument() {
        var product = new Product();
        var blank = dao.detail(product).orElseThrow();
        assertNull(blank.id());
        assertTrue(blank.images().isEmpty());
        assertEquals("", blank.description());
        assertTrue(blank.extraAttrs().isEmpty());

        product.setObjectId("doc-1");
        when(documents.findById("doc-1")).thenReturn(Optional.of(
                new ProductDetailPo("doc-1", List.of("a"), "desc", Map.of("k", "v"))));
        var detail = dao.detail(product).orElseThrow();
        assertEquals("doc-1", detail.id());
        assertEquals(List.of("a"), detail.images());
        assertEquals("desc", detail.description());
        assertEquals(Map.of("k", "v"), detail.extraAttrs());

        product.setObjectId("doc-2");
        when(documents.findById("doc-2")).thenReturn(Optional.empty());
        assertTrue(dao.detail(product).isEmpty());
    }

    @Test
    void replaceDetailRollsBackNewDocumentAndIgnoresCommitWithoutPrevious() {
        TransactionSynchronizationManager.initSynchronization();
        var newDoc = new ProductDetailPo("new-doc", List.of("i"), "d", Map.of());
        when(documents.insert(any(ProductDetailPo.class))).thenReturn(newDoc);
        var product = new Product();

        dao.replaceDetail(product, new ProductDetail(null, List.of("i"), "d", Map.of()));

        assertEquals("new-doc", product.getObjectId());
        var syncs = List.copyOf(TransactionSynchronizationManager.getSynchronizations());
        assertFalse(syncs.isEmpty());
        syncs.forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        verify(documents).deleteById("new-doc");
        syncs.forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
        verify(documents, times(1)).deleteById(anyString());
    }

    @Test
    void replaceDetailDeletesPreviousDocumentAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        var newDoc = new ProductDetailPo("new-doc-2", List.of("i"), "d", Map.of());
        when(documents.insert(any(ProductDetailPo.class))).thenReturn(newDoc);
        var product = new Product();
        product.setObjectId("old-doc");

        dao.replaceDetail(product, new ProductDetail(null, List.of("i"), "d", Map.of()));

        assertEquals("new-doc-2", product.getObjectId());
        var syncs = List.copyOf(TransactionSynchronizationManager.getSynchronizations());
        syncs.forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
        verify(documents).deleteById("old-doc");
        verify(documents, never()).deleteById("new-doc-2");
    }

    @Test
    void discardDetailSkipsNullAndDeletesImmediatelyWithoutTransaction() {
        var product = new Product();
        dao.discardDetail(product);
        verifyNoInteractions(documents);

        product.setObjectId("doc-9");
        dao.discardDetail(product);
        verify(documents).deleteById("doc-9");
    }

    @Test
    void viewExecutesRedisScript() {
        var product = new Product();
        product.setId(5L);
        product.setViews(7);
        when(redis.execute(any(DefaultRedisScript.class), anyList(), any(Object[].class))).thenReturn(12L);

        assertEquals(12L, dao.view(product));
        verify(redis).execute(any(DefaultRedisScript.class), eq(List.of("P_VIEWS:5")), eq("7"));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void searchBuildsSpecificationWithAllFilters() {
        var page = PageRequest.of(0, 10);
        when(products.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(po(5L)), page, 1));

        var result = dao.search(9L, 1L, " 教材 ", 100L, 900L, 2, 3, true, page);

        assertEquals(1, result.size());
        assertEquals("教材5", result.get(0).getTitle());
        ArgumentCaptor<Specification> captor = ArgumentCaptor.forClass(Specification.class);
        verify(products).findAll(captor.capture(), eq(page));

        Root<ProductPo> root = mock(Root.class, RETURNS_DEEP_STUBS);
        CriteriaQuery<?> query = mock(CriteriaQuery.class, RETURNS_DEEP_STUBS);
        CriteriaBuilder cb = mock(CriteriaBuilder.class, RETURNS_DEEP_STUBS);
        assertNotNull(captor.getValue().toPredicate(root, query, cb));

        dao.search(null, null, "   ", null, null, null, null, false, page);
        verify(products, times(2)).findAll(any(Specification.class), eq(page));
    }
}
