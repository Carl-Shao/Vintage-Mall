package cn.vintage.goods;

import cn.vintage.core.aop.*;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.controller.*;
import cn.vintage.goods.dao.*;
import cn.vintage.goods.dao.bo.*;
import cn.vintage.goods.mapper.jpa.OrderEventPoMapper;
import cn.vintage.goods.mapper.mongo.ProductDetailPoMapper;
import cn.vintage.goods.mapper.po.*;
import cn.vintage.goods.service.OrderStockService;
import cn.vintage.goods.service.listener.*;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.*;
import org.springframework.web.bind.annotation.RequestMapping;
import java.lang.reflect.Method;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsBehaviorTest {
    private final UserDto owner = new UserDto(9L, "seller", 0);
    private Product product() {
        Product p = new Product();
        p.setId(8L);
        p.setSellerId(owner.getId());
        p.setConditionLevel(2);
        p.setDeliveryType(3);
        p.setFreightFee(0L);
        p.setStatus(Product.ONSHELF);
        return p;
    }

    @Test void onlyOwnerCanEditAndTerminalStatesCannotBeRelisted() {
        var p = product();
        var other = new UserDto(3L, "other", 0);
        assertEquals(ReturnNo.RESOURCE_ID_OUTSCOPE, assertThrows(BusinessException.class, () -> p.edit(other, null)).getErrno());
        assertThrows(BusinessException.class, () -> p.shelf(other, false));
        assertThrows(BusinessException.class, () -> p.delete(other));
        p.shelf(owner, false);
        assertThrows(BusinessException.class, p::reserve);
        p.shelf(owner, true);
        p.reserve();
        assertEquals(Product.LOCKED, p.getStatus());
        assertThrows(BusinessException.class, () -> p.shelf(owner, true));
        p.ban();
        p.restoreQuantity();
        assertEquals(Product.BANNED, p.getStatus());
        assertThrows(BusinessException.class, () -> p.shelf(owner, true));
    }

    @Test void privateEndpointsUseCurrentAuthenticationAnnotations() {
        for (Class<?> controller : List.of(AdminGoodsController.class, ProductController.class)) {
            for (Method method : controller.getDeclaredMethods()) {
                if (method.isSynthetic()) continue; // JaCoCo 注入的 jacocoInit 等合成方法不算接口方法
                assertTrue(method.isAnnotationPresent(Audit.class), () -> controller.getSimpleName() + "#" + method.getName());
                assertTrue(Arrays.stream(method.getParameters()).anyMatch(p -> p.isAnnotationPresent(LoginUser.class)));
                if (controller == AdminGoodsController.class) assertTrue(method.isAnnotationPresent(RequireAdmin.class));
            }
        }
        assertEquals("/internal", InternalGoodsController.class.getAnnotation(RequestMapping.class).value()[0]);
    }

    @Test void duplicatedAndOutOfOrderMessagesCannotReleaseAnotherSale() {
        var products = mock(ProductDao.class);
        var events = mock(OrderEventPoMapper.class);
        var p = product();
        when(products.lockIncludingDeleted(8L)).thenReturn(p);
        Map<String, OrderEventPo> rows = new HashMap<>();
        when(events.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(rows.get(inv.getArgument(0, String.class))));
        when(events.save(any())).thenAnswer(inv -> {
            OrderEventPo row = inv.getArgument(0);
            rows.put(row.getOrderSn(), row);
            return row;
        });
        var service = new OrderStockService(products, events);
        var cancels = new RevokeOrderConsumer(service);
        var early = new OrderEvent("cancel-first", 8L);
        cancels.onMessage(early);
        assertThrows(BusinessException.class, () -> service.reserve(early));
        assertEquals(Product.ONSHELF, p.getStatus());
        var a = new OrderEvent("A", 8L);
        service.reserve(a);
        service.reserve(a);
        assertEquals(Product.LOCKED, p.getStatus());
        cancels.onMessage(a);
        var b = new OrderEvent("B", 8L);
        service.reserve(b);
        cancels.onMessage(a);
        assertEquals(Product.LOCKED, p.getStatus());
    }

    @Test void failedMysqlWriteCleansOnlyTheNewMongoDocument() {
        var docs = mock(ProductDetailPoMapper.class);
        when(docs.insert(any(ProductDetailPo.class))).thenAnswer(inv -> inv.getArgument(0));
        var dao = new ProductDao(null, docs, null, null, null);
        var p = product();
        p.setObjectId("old");
        TransactionSynchronizationManager.initSynchronization();
        try {
            dao.replaceDetail(p, new ProductDetail(null, List.of("photo"), "描述", Map.of("颜色","蓝")));
            assertNotEquals("old", p.getObjectId());
            TransactionSynchronizationManager.getSynchronizations().forEach(sync ->
                    sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
            verify(docs).deleteById(p.getObjectId());
            verify(docs, never()).deleteById("old");
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test void categoryFollowsItsParentWithoutRecursingPastTheSyntheticRoot() {
        var dao = mock(CategoryDao.class);
        Category root = new Category();
        root.setPid(-1L);
        Category category = new Category();
        category.setPid(0L);
        category.setCategoryDao(dao);
        when(dao.findById(0L)).thenReturn(root);
        assertSame(root, category.getParent());
        assertNull(root.getParent());
    }
}
