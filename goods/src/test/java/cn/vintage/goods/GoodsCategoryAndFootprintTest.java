package cn.vintage.goods;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.controller.vo.CategoryVo;
import cn.vintage.goods.dao.CategoryDao;
import cn.vintage.goods.dao.FootprintDao;
import cn.vintage.goods.dao.GoodsCache;
import cn.vintage.goods.dao.bo.Category;
import cn.vintage.goods.mapper.jpa.CategoryPoMapper;
import cn.vintage.goods.mapper.jpa.ProductPoMapper;
import cn.vintage.goods.mapper.mongo.FootprintPoMapper;
import cn.vintage.goods.mapper.po.CategoryPo;
import cn.vintage.goods.mapper.po.FootprintPo;
import cn.vintage.goods.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsCategoryAndFootprintTest {

    private CategoryPo po(long id, long pid, int sort) {
        var po = new CategoryPo();
        po.setId(id);
        po.setName("c" + id);
        po.setPid(pid);
        po.setSortOrder(sort);
        po.setDeleted(0);
        return po;
    }

    private final CategoryPoMapper mapper = mock(CategoryPoMapper.class);
    private final ProductPoMapper products = mock(ProductPoMapper.class);
    private final GoodsCache cache = mock(GoodsCache.class);
    private final CategoryDao dao = new CategoryDao(mapper, products, cache);
    private final UserDto admin = new UserDto(1L, "admin", 1);

    private void passThroughCache() {
        when(cache.get(anyString(), eq(Category.class), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            var supplier = (java.util.function.Supplier<Category>) inv.getArgument(2);
            return supplier.get();
        });
    }

    @Test
    void findByIdReturnsCachedCategoryAndAttachesDao() {
        passThroughCache();
        when(mapper.findById(5L)).thenReturn(Optional.of(po(5L, 1L, 1)));
        var category = dao.findById(5L);
        assertEquals(Long.valueOf(5L), category.getId());
        assertEquals("c5", category.getName());
        assertSame(dao, category.getCategoryDao());

        when(mapper.findById(6L)).thenReturn(Optional.empty());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, assertThrows(BusinessException.class, () -> dao.findById(6L)).getErrno());

        var deleted = po(7L, 1L, 1);
        deleted.setDeleted(1);
        when(mapper.findById(7L)).thenReturn(Optional.of(deleted));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, assertThrows(BusinessException.class, () -> dao.findById(7L)).getErrno());
    }

    @Test
    void saveCreatesChildCategoryAndInvalidatesCache() {
        when(mapper.lock(0L)).thenReturn(Optional.of(po(0L, -1L, 0)));
        when(mapper.lock(1L)).thenReturn(Optional.of(po(1L, 0L, 1)));
        when(mapper.saveAndFlush(any(CategoryPo.class))).thenAnswer(inv -> {
            CategoryPo saved = inv.getArgument(0);
            saved.setId(101L);
            return saved;
        });

        var dto = dao.save(null, new CategoryVo("教材", 1L, 2), admin);

        assertEquals("教材", dto.name());
        var captor = ArgumentCaptor.forClass(CategoryPo.class);
        verify(mapper).saveAndFlush(captor.capture());
        assertEquals(Long.valueOf(1L), captor.getValue().getPid());
        assertEquals(Long.valueOf(1L), captor.getValue().getCreatorId());
        assertEquals("admin", captor.getValue().getCreatorName());
        verify(cache).invalidate("C101", "C_TREE");
    }

    @Test
    void saveRejectsThirdLevelSelfParentAndPublicParent() {
        when(mapper.lock(0L)).thenReturn(Optional.of(po(0L, -1L, 0)));
        when(mapper.lock(101L)).thenReturn(Optional.of(po(101L, 1L, 1)));
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class,
                () -> dao.save(null, new CategoryVo("x", 101L, 1), admin)).getErrno());

        when(mapper.lock(1L)).thenReturn(Optional.of(po(1L, 0L, 1)));
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class,
                () -> dao.save(1L, new CategoryVo("x", 1L, 1), admin)).getErrno());

        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> dao.save(0L, new CategoryVo("x", 1L, 1), admin)).getErrno());
    }

    @Test
    void saveUpdateRequiresEmptyWhenChangingParent() {
        when(mapper.lock(0L)).thenReturn(Optional.of(po(0L, -1L, 0)));
        when(mapper.lock(1L)).thenReturn(Optional.of(po(1L, 0L, 1)));
        when(mapper.lock(102L)).thenReturn(Optional.of(po(102L, 1L, 2)));
        when(mapper.existsByPidAndDeleted(102L, 0)).thenReturn(true);

        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> dao.save(102L, new CategoryVo("move", 0L, 2), admin)).getErrno());
        verify(mapper, never()).saveAndFlush(any());

        when(mapper.existsByPidAndDeleted(103L, 0)).thenReturn(false);
        when(products.existsByCategoryIdAndDeletedFalse(103L)).thenReturn(true);
        when(mapper.lock(103L)).thenReturn(Optional.of(po(103L, 1L, 3)));
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> dao.save(103L, new CategoryVo("move", 0L, 3), admin)).getErrno());

        // same parent skips emptiness check and updates in place
        when(mapper.lock(104L)).thenReturn(Optional.of(po(104L, 1L, 4)));
        var updated = dao.save(104L, new CategoryVo("renamed", 1L, 9), admin);
        assertEquals("renamed", updated.name());
        verify(mapper).saveAndFlush(any(CategoryPo.class));
        verify(cache).invalidate("C104", "C_TREE");
    }

    @Test
    void deleteChecksRootChildrenAndProducts() {
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> dao.delete(0L, admin)).getErrno());

        when(mapper.lock(0L)).thenReturn(Optional.of(po(0L, -1L, 0)));
        when(mapper.lock(2L)).thenReturn(Optional.of(po(2L, 0L, 2)));
        when(mapper.existsByPidAndDeleted(2L, 0)).thenReturn(false);
        when(products.existsByCategoryIdAndDeletedFalse(2L)).thenReturn(false);

        dao.delete(2L, admin);

        // 注意：生产代码 delete 标记 deleted=1 后未调用 saveAndFlush，只清缓存（现有实现）
        verify(mapper, never()).saveAndFlush(any());
        verify(cache).invalidate("C2", "C_TREE");
    }

    @Test
    void categoryServiceDelegatesSaveAndDelete() {
        var categoryDao = mock(CategoryDao.class);
        var service = new CategoryService(categoryDao);
        var vo = new CategoryVo("教材", 1L, 2);
        var saved = new cn.vintage.goods.service.dto.CategoryDto(101L, "教材", 1L, 2, List.of());
        when(categoryDao.save(null, vo, admin)).thenReturn(saved);

        assertSame(saved, service.save(null, vo, admin));
        service.delete(101L, admin);

        verify(categoryDao).delete(101L, admin);
    }

    @Test
    void categoryServiceDelegates() {
        var service = new CategoryService(dao);
        when(cache.list(eq("C_TREE"), eq(cn.vintage.goods.service.dto.CategoryDto.class), any())).thenReturn(List.of());
        assertTrue(service.getTree().isEmpty());
    }

    @Test
    void footprintDaoVisitUpsertsListAndRemove() {
        var mongo = mock(MongoTemplate.class);
        var repo = mock(FootprintPoMapper.class);
        var dao = new FootprintDao(mongo, repo);

        dao.visit(7L, 9L);
        verify(mongo).upsert(any(Query.class), any(Update.class), eq(FootprintPo.class));

        var now = Instant.parse("2026-12-22T10:00:00Z");
        var page = PageRequest.of(0, 10);
        when(repo.findByUserIdOrderByViewedAtDesc(7L, page))
                .thenReturn(List.of(new FootprintPo("7_9", 7L, 9L, now)));
        var list = dao.list(7L, page);
        assertEquals(1, list.size());
        assertEquals("7_9", list.get(0).id());
        assertEquals(now, list.get(0).viewedAt());

        dao.remove(7L, 9L);
        verify(repo).deleteById("7_9");
    }
}
