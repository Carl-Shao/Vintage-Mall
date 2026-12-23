package cn.vintage.goods;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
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
import cn.vintage.goods.mapper.jpa.OrderEventPoMapper;
import cn.vintage.goods.mapper.jpa.ProductPoMapper;
import cn.vintage.goods.mapper.po.OrderEventPo;
import cn.vintage.goods.service.FavoriteService;
import cn.vintage.goods.service.OrderStockService;
import cn.vintage.goods.service.ProductService;
import cn.vintage.goods.service.listener.OrderEvent;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsServiceGapsTest {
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
        return p;
    }

    @Test
    void publishValidatesRegionAndExtraAttrsNullDefaults() {
        when(regions.findById(2L)).thenReturn(new InternalReturnObject<>(new cn.vintage.goods.dao.openfeign.dto.RegionDto(2L, "r", "r")));
        doAnswer(inv -> null).when(products).save(any(), any());
        var vo = new ProductVo(101L, "教材", 500L, null, 2, 1, null, null, 2L,
                List.of("i"), "d", null);
        service.publish(vo, seller);
        verify(regions).findById(2L);
        verify(categories).requireLeaf(101L);
        verify(products).replaceDetail(any(), argThat(d -> d.extraAttrs().isEmpty()));
    }

    @Test
    void publishWrapsFeignFailuresAndMissingData() {
        when(regions.findById(2L)).thenReturn(null);
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, assertThrows(BusinessException.class,
                () -> service.publish(new ProductVo(101L, "t", 1L, null, 2, 1, 0L, null, 2L, List.of("i"), "d", null), seller)).getErrno());

        when(regions.findById(2L)).thenReturn(new InternalReturnObject<>(ReturnNo.RESOURCE_ID_NOTEXIST.getErrNo(), "no"));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, assertThrows(BusinessException.class,
                () -> service.publish(new ProductVo(101L, "t", 1L, null, 2, 1, 0L, null, 2L, List.of("i"), "d", null), seller)).getErrno());

        when(regions.findById(2L)).thenReturn(new InternalReturnObject<>(ReturnNo.OK.getErrNo(), "ok", null));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, assertThrows(BusinessException.class,
                () -> service.publish(new ProductVo(101L, "t", 1L, null, 2, 1, 0L, null, 2L, List.of("i"), "d", null), seller)).getErrno());
    }

    @Test
    void editValidatesCategoryRegionAndMissingDetail() {
        var mod = new ProductModVo(102L, "新标题", 600L, 700L, 3, 2, 10L, "南门", 2L, List.of("n"),
                "新描述", Map.of("k", "v"));
        var p = product(Product.ONSHELF);
        when(products.lock(8L)).thenReturn(p);
        when(products.detail(p)).thenReturn(Optional.of(new ProductDetail("doc1", List.of("o"), "old", Map.of())));
        when(regions.findById(2L)).thenReturn(new InternalReturnObject<>(new cn.vintage.goods.dao.openfeign.dto.RegionDto(2L, "r", "r")));

        service.edit(8L, mod, seller);

        assertEquals("新标题", p.getTitle());
        assertEquals(600L, p.getPrice());
        assertEquals(700L, p.getOriginalPrice());
        assertEquals(102L, p.getCategoryId());
        assertEquals(3, p.getConditionLevel());
        assertEquals(2, p.getDeliveryType());
        assertEquals(10L, p.getFreightFee());
        assertEquals("南门", p.getPlace());
        assertEquals(2L, p.getRegionId());
        assertEquals("n", p.getCoverImage());
        verify(categories).requireLeaf(102L);
        verify(products).replaceDetail(eq(p), argThat(d -> d.description().equals("新描述")
                && d.images().equals(List.of("n")) && d.extraAttrs().equals(Map.of("k", "v"))));

        var emptyDetail = product(Product.ONSHELF);
        when(products.lock(8L)).thenReturn(emptyDetail);
        when(products.detail(emptyDetail)).thenReturn(Optional.empty());
        var ex = assertThrows(BusinessException.class, () -> service.edit(8L, mod, seller));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, ex.getErrno());
    }

    @Test
    void shelfDeleteAndBanDelegateToDomain() {
        var p = product(Product.ONSHELF);
        when(products.lock(8L)).thenReturn(p);
        service.shelf(8L, false, seller);
        assertEquals(Product.OFFSHELF, p.getStatus());
        service.shelf(8L, true, seller);
        assertEquals(Product.ONSHELF, p.getStatus());

        service.delete(8L, seller);
        assertTrue(p.isDeleted());
        verify(products).discardDetail(p);

        var banned = product(Product.ONSHELF);
        when(products.lock(8L)).thenReturn(banned);
        service.ban(8L, seller);
        assertEquals(Product.BANNED, banned.getStatus());
    }

    @Test
    void detailReloadsWhenDetailMissingAndSellerLookupFails() {
        var first = product(Product.ONSHELF);
        var second = product(Product.ONSHELF);
        when(products.cached(8L)).thenReturn(first);
        when(products.detail(first)).thenReturn(Optional.empty());
        when(products.current(8L)).thenReturn(second);
        when(products.detail(second)).thenReturn(Optional.of(new ProductDetail("d", List.of("i"), "x", Map.of())));
        when(users.findById(9L)).thenReturn(new InternalReturnObject<>(new SimpleUserDto(9L, "s", "a", 1)));
        when(products.view(second)).thenReturn(7L);

        var dto = service.detail(8L, null);
        assertEquals(7L, dto.views());
        assertEquals("x", dto.detail().description());
        verify(footprints, never()).visit(any(), any());

        when(products.cached(8L)).thenReturn(second);
        when(products.detail(second)).thenReturn(Optional.empty());
        when(products.current(8L)).thenReturn(second);
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR,
                assertThrows(BusinessException.class, () -> service.detail(8L, null)).getErrno());
    }

    @Test
    void listSupportsPriceDescAndEmptyResult() {
        when(products.search(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq(false), any(Pageable.class)))
                .thenReturn(List.of());
        assertTrue(service.list(null, null, null, null, null, null, null, "priceDesc", 1, 10, false).getList().isEmpty());
        verify(products).search(any(), any(), any(), any(), any(), any(), any(), eq(false), argThat(page ->
                page.getSort().toString().contains("price: DESC")));
    }

    @Test
    void productDomainGuards() {
        var p = product(Product.ONSHELF);
        var blank = new ProductModVo(null, " ", null, null, null, null, null, null, null, null, null, null);
        assertEquals(ReturnNo.FIELD_NOTVALID,
                assertThrows(BusinessException.class, () -> p.edit(seller, blank)).getErrno());
        var blankDesc = new ProductModVo(null, null, null, null, null, null, null, null, null, null, " ", null);
        assertEquals(ReturnNo.FIELD_NOTVALID,
                assertThrows(BusinessException.class, () -> p.edit(seller, blankDesc)).getErrno());

        p.delete(seller);
        assertTrue(p.isDeleted());
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class, p::reserve).getErrno());

        var locked = product(Product.LOCKED);
        locked.completeSale();
        assertEquals(Product.SOLD, locked.getStatus());
        locked.completeSale();
        var banned = product(Product.BANNED);
        banned.completeSale();
        assertEquals(Product.BANNED, banned.getStatus());
        var onShelf = product(Product.ONSHELF);
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class, onShelf::completeSale).getErrno());
    }

    @Test
    void orderStockReserveCompleteRevokeEdges() {
        var eventMapper = mock(OrderEventPoMapper.class);
        var stock = new OrderStockService(products, eventMapper);
        var p = product(Product.ONSHELF);
        when(products.lockIncludingDeleted(8L)).thenReturn(p);
        Map<String, OrderEventPo> rows = new HashMap<>();
        when(eventMapper.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(rows.get(inv.getArgument(0, String.class))));
        when(eventMapper.save(any())).thenAnswer(inv -> {
            OrderEventPo row = inv.getArgument(0);
            rows.put(row.getOrderSn(), row);
            return row;
        });

        var a = new OrderEvent("A", 8L);
        stock.reserve(a);
        assertEquals(Product.LOCKED, p.getStatus());
        // 重复 reserve 幂等
        stock.reserve(a);
        stock.complete(a);
        assertEquals(Product.SOLD, p.getStatus());

        var b = new OrderEvent("B", 8L);
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class, () -> stock.complete(b)).getErrno());

        var revoked = new OrderEvent("C", 8L);
        stock.revoke(revoked);
        assertTrue(rows.get("C").isRevoked());
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class, () -> stock.reserve(revoked)).getErrno());

        var mismatch = new OrderEvent("A", 9L);
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class, () -> stock.reserve(mismatch)).getErrno());
        assertThrows(IllegalArgumentException.class, () -> stock.reserve(new OrderEvent(" ", 8L)));
    }

    @Test
    void favoriteRemoveListAndForgetDelegate() {
        var favorites = mock(FavoriteDao.class);
        var fp = mock(FootprintDao.class);
        var service = new FavoriteService(favorites, products, fp);
        var now = Instant.now();
        when(favorites.list(eq(7L), any(Pageable.class))).thenReturn(List.of(new cn.vintage.goods.dao.bo.Favorite(3L, 7L, 9L)));
        assertEquals(1, service.list(7L, 1, 10).getList().size());
        service.remove(7L, 9L);
        verify(favorites).remove(7L, 9L);
        service.forget(7L, 9L);
        verify(fp).remove(7L, 9L);
    }

    @Test
    void startupRunnerReaddsActiveIdsInPagesAndMarksReady() {
        var mapper = mock(ProductPoMapper.class);
        var bloom = mock(ProductBloomFilter.class);
        var runner = new cn.vintage.goods.config.StartupRunner(mapper, bloom, mock(cn.vintage.goods.service.CategoryService.class));
        when(mapper.activeIds(eq(0L), any(Pageable.class))).thenReturn(List.of(1L, 2L));
        when(mapper.activeIds(eq(2L), any(Pageable.class))).thenReturn(List.of());
        runner.run(null);
        verify(bloom).add(1);
        verify(bloom).add(2);
        verify(bloom).ready();
    }
}
