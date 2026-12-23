package cn.vintage.goods.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.mapper.jpa.CategoryPoMapper;
import cn.vintage.goods.mapper.jpa.FavoritePoMapper;
import cn.vintage.goods.mapper.jpa.ProductPoMapper;
import cn.vintage.goods.mapper.po.CategoryPo;
import cn.vintage.goods.mapper.po.FavoritePo;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsDaoTest {

    private CategoryPo category(long id, long pid, int sort) {
        var po = new CategoryPo();
        po.setId(id);
        po.setName("c" + id);
        po.setPid(pid);
        po.setSortOrder(sort);
        po.setDeleted(0);
        return po;
    }

    @Test
    void treeGroupsTwoLevelsAndLeafCheckRequiresChildCategory() throws Exception {
        var mapper = mock(CategoryPoMapper.class);
        var cache = mock(GoodsCache.class);
        doAnswer(inv -> ((Supplier<?>) inv.getArgument(2)).get())
                .when(cache).list(eq("C_TREE"), eq(cn.vintage.goods.service.dto.CategoryDto.class), any());
        var dao = new CategoryDao(mapper, mock(ProductPoMapper.class), cache);

        when(mapper.findByDeletedOrderBySortOrderAscIdAsc(0)).thenReturn(List.of(
                category(1L, 0L, 2), category(2L, 0L, 1),
                category(101L, 1L, 1), category(102L, 1L, 2)));
        var tree = dao.tree();
        assertEquals(2, tree.size());
        assertEquals(Long.valueOf(1L), tree.get(0).id());
        assertEquals(2, tree.get(0).children().size());
        assertEquals(Long.valueOf(101L), tree.get(0).children().get(0).id());
        assertTrue(tree.get(1).children().isEmpty());

        when(mapper.lock(1L)).thenReturn(Optional.of(category(1L, 0L, 1)));
        var ex = assertThrows(BusinessException.class, () -> dao.requireLeaf(1L));
        assertEquals(ReturnNo.FIELD_NOTVALID, ex.getErrno());

        when(mapper.lock(101L)).thenReturn(Optional.of(category(101L, 1L, 1)));
        assertDoesNotThrow(() -> dao.requireLeaf(101L));
    }

    @Test
    void favoriteAddIsIdempotentForExistingRow() {
        var mapper = mock(FavoritePoMapper.class);
        var dao = new FavoriteDao(mapper);
        var user = new UserDto(7L, "buyer", 0);

        var existing = new FavoritePo();
        existing.setId(3L);
        existing.setUserId(7L);
        existing.setProductId(9L);
        when(mapper.findByUserIdAndProductId(7L, 9L)).thenReturn(Optional.of(existing));
        var favorite = dao.add(user, 9L);
        assertEquals(Long.valueOf(3L), favorite.id());
        verify(mapper, never()).save(any());

        when(mapper.findByUserIdAndProductId(7L, 10L)).thenReturn(Optional.empty());
        when(mapper.save(any(FavoritePo.class))).thenAnswer(inv -> {
            var po = (FavoritePo) inv.getArgument(0);
            po.setId(4L);
            return po;
        });
        assertEquals(Long.valueOf(4L), dao.add(user, 10L).id());
    }
}
