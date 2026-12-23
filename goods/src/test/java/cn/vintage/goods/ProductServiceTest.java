package cn.vintage.goods;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.controller.vo.ProductModVo;
import cn.vintage.goods.controller.vo.ProductVo;
import cn.vintage.goods.dao.*;
import cn.vintage.goods.dao.bo.Product;
import cn.vintage.goods.dao.bo.ProductDetail;
import cn.vintage.goods.dao.openfeign.RegionDao;
import cn.vintage.goods.dao.openfeign.UserDao;
import cn.vintage.goods.dao.openfeign.dto.SimpleUserDto;
import cn.vintage.goods.service.ProductService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {
    private final ProductDao products = mock(ProductDao.class);
    private final CategoryDao categories = mock(CategoryDao.class);
    private final UserDao users = mock(UserDao.class);
    private final RegionDao regions = mock(RegionDao.class);
    private final FootprintDao footprints = mock(FootprintDao.class);
    private final ProductService service = new ProductService(products, categories, users, regions, footprints);

    private final UserDto seller = new UserDto(9L, "seller", 0);
    private final UserDto other = new UserDto(3L, "other", 0);

    private Product product(int status) {
        var p = new Product();
        p.setId(8L);
        p.setSellerId(9L);
        p.setStatus(status);
        p.setConditionLevel(2);
        p.setDeliveryType(3);
        p.setPrice(500L);
        p.setFreightFee(0L);
        p.setViews(5);
        return p;
    }

    private ProductVo publishVo() {
        return new ProductVo(101L, "教材", 500L, 800L, 2, 3, 0L, "南门", null,
                List.of("img1"), "描述", Map.of("成色", "九成新"));
    }

    @Test
    void publishSetsSellerOnShelfStatusAndStoresDetail() {
        doAnswer(inv -> {
            var p = (Product) inv.getArgument(0);
            p.setId(11L);
            return null;
        }).when(products).save(any(), any());

        var dto = service.publish(publishVo(), seller);

        assertEquals(Long.valueOf(11L), dto.id());
        assertEquals(Long.valueOf(9L), dto.sellerId());
        assertEquals(Product.ONSHELF, dto.status());
        verify(categories).requireLeaf(101L);
        var detail = ArgumentCaptor.forClass(ProductDetail.class);
        verify(products).replaceDetail(any(Product.class), detail.capture());
        assertEquals("描述", detail.getValue().description());
    }

    @Test
    void editRejectsNonOwnerAndKeepsUnchangedDetailFields() {
        var mod = new ProductModVo(null, null, null, null, null, null, null, null, null, null, "新描述", null);
        when(products.lock(8L)).thenReturn(product(Product.ONSHELF));
        assertEquals(ReturnNo.RESOURCE_ID_OUTSCOPE,
                assertThrows(BusinessException.class, () -> service.edit(8L, mod, other)).getErrno());

        var owned = product(Product.ONSHELF);
        owned.setObjectId("doc1");
        when(products.lock(8L)).thenReturn(owned);
        when(products.detail(owned)).thenReturn(Optional.of(new ProductDetail("doc1", List.of("old.jpg"), "旧描述", Map.of())));
        service.edit(8L, mod, seller);

        var detail = ArgumentCaptor.forClass(ProductDetail.class);
        verify(products).replaceDetail(any(Product.class), detail.capture());
        assertEquals("新描述", detail.getValue().description());
        assertEquals(List.of("old.jpg"), detail.getValue().images());
    }

    @Test
    void listValidatesPriceRangeAndSortAndDelegatesSearch() {
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class,
                () -> service.list(null, null, null, 100L, 50L, null, null, "newest", 1, 10, true)).getErrno());
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class,
                () -> service.list(null, null, null, null, null, null, null, "bogus", 1, 10, true)).getErrno());

        when(products.search(isNull(), eq(101L), eq("教材"), isNull(), isNull(), isNull(), isNull(), eq(true), any()))
                .thenReturn(List.of(product(Product.ONSHELF)));
        var page = service.list(null, 101L, "教材", null, null, null, null, "priceAsc", 1, 10, true);
        assertEquals(1, page.getList().size());
        assertEquals(Long.valueOf(8L), page.getList().get(0).id());
    }

    @Test
    void detailHidesBannedProductFromStrangersButShowsOwnerAndRecordsFootprint() {
        when(products.cached(8L)).thenReturn(product(Product.BANNED));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> service.detail(8L, null)).getErrno());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> service.detail(8L, 3L)).getErrno());

        var onShelf = product(Product.ONSHELF);
        when(products.cached(8L)).thenReturn(onShelf);
        when(products.detail(onShelf)).thenReturn(Optional.of(new ProductDetail("d1", List.of("i"), "描述", Map.of())));
        when(users.findById(9L)).thenReturn(new cn.vintage.core.model.InternalReturnObject<>(
                new SimpleUserDto(9L, "seller", "a.png", 100)));
        when(products.view(onShelf)).thenReturn(6L);

        var dto = service.detail(8L, 3L);
        assertEquals(6L, dto.views());
        assertEquals("seller", dto.seller().nickname());
        verify(footprints).visit(3L, 8L);

        var anon = service.detail(8L, null);
        assertEquals(6L, anon.views());
        verify(footprints, times(1)).visit(any(), any());
    }
}
