package cn.vintage.goods;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.controller.vo.ProductModVo;
import cn.vintage.goods.controller.vo.ProductVo;
import cn.vintage.goods.dao.CategoryDao;
import cn.vintage.goods.dao.FootprintDao;
import cn.vintage.goods.dao.ProductDao;
import cn.vintage.goods.dao.bo.Product;
import cn.vintage.goods.dao.bo.ProductDetail;
import cn.vintage.goods.dao.openfeign.RegionDao;
import cn.vintage.goods.dao.openfeign.UserDao;
import cn.vintage.goods.dao.openfeign.dto.RegionDto;
import cn.vintage.goods.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceCoverageTest {
    private final ProductDao products = mock(ProductDao.class);
    private final CategoryDao categories = mock(CategoryDao.class);
    private final UserDao users = mock(UserDao.class);
    private final RegionDao regions = mock(RegionDao.class);
    private final FootprintDao footprints = mock(FootprintDao.class);
    private final ProductService service = new ProductService(products, categories, users, regions, footprints);
    private final UserDto seller = new UserDto(9L, "seller", 0);

    private Product product(int status) {
        var p = new Product();
        p.setId(8L);
        p.setSellerId(9L);
        p.setCategoryId(101L);
        p.setStatus(status);
        p.setConditionLevel(2);
        p.setDeliveryType(3);
        p.setPrice(500L);
        p.setFreightFee(0L);
        p.setViews(5);
        p.setObjectId("doc1");
        p.setTitle("教材");
        return p;
    }

    @Test
    void publishMapsUnknownFeignErrnoToInternalServerError() {
        when(regions.findById(2L)).thenReturn(new InternalReturnObject<>(888888, "unknown", null));

        var ex = assertThrows(BusinessException.class, () -> service.publish(
                new ProductVo(101L, "教材", 500L, null, 2, 1, 0L, null, 2L,
                        List.of("i"), "d", null), seller));

        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, ex.getErrno());
        assertEquals("unknown", ex.getMessage());
    }

    @Test
    void editSkipsDetailReplacementWhenNoDocumentFieldsProvided() {
        var p = product(Product.ONSHELF);
        when(products.lock(8L)).thenReturn(p);

        service.edit(8L, new ProductModVo(null, "只改标题", null, null, null, null, null, null, null,
                null, null, null), seller);

        assertEquals("只改标题", p.getTitle());
        verify(products, never()).detail(any());
        verify(products, never()).replaceDetail(any(), any());
        verify(products).save(p, seller);
    }

    @Test
    void editMergesPartialDocumentFieldsWithExistingDetail() {
        var p = product(Product.ONSHELF);
        when(products.lock(8L)).thenReturn(p);
        when(products.detail(p)).thenReturn(Optional.of(
                new ProductDetail("old", List.of("old-img"), "old-desc", Map.of("old", "v"))));

        service.edit(8L, new ProductModVo(null, null, null, null, null, null, null, null, null,
                null, "new-desc", null), seller);

        verify(products).replaceDetail(eq(p), argThat(d -> d.images().equals(List.of("old-img"))
                && "new-desc".equals(d.description())
                && d.extraAttrs().equals(Map.of("old", "v"))));

        var p2 = product(Product.ONSHELF);
        when(products.lock(8L)).thenReturn(p2);
        when(products.detail(p2)).thenReturn(Optional.of(
                new ProductDetail("old", List.of("old-img"), "old-desc", Map.of("old", "v"))));

        service.edit(8L, new ProductModVo(null, null, null, null, null, null, null, null, null,
                List.of("new-img"), null, null), seller);

        verify(products).replaceDetail(eq(p2), argThat(d -> d.images().equals(List.of("new-img"))
                && "old-desc".equals(d.description())
                && d.extraAttrs().equals(Map.of("old", "v"))));
    }

    @Test
    void internalReturnsSummaryFromCurrentProduct() {
        when(products.current(8L)).thenReturn(product(Product.ONSHELF));

        var dto = service.internal(8L);

        assertEquals(8L, dto.id());
        assertEquals("教材", dto.title());
    }

    @Test
    void listSupportsNewestSort() {
        when(products.search(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq(true), any(Pageable.class)))
                .thenReturn(List.of());

        var page = service.list(null, null, null, null, null, null, null, "newest", 1, 10, true);

        assertTrue(page.getList().isEmpty());
        verify(products).search(any(), any(), any(), any(), any(), any(), any(), eq(true), argThat(request ->
                request.getSort().toString().contains("id: DESC")
                        && !request.getSort().toString().contains("price")));
    }
}
