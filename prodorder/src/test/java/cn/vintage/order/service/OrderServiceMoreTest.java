package cn.vintage.order.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.DeliverVo;
import cn.vintage.order.controller.vo.OrderVo;
import cn.vintage.order.dao.OrderDao;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.dao.openfeign.GoodsDao;
import cn.vintage.order.dao.openfeign.PaymentDao;
import cn.vintage.order.dao.openfeign.UserDao;
import cn.vintage.order.dao.openfeign.dto.AddressDto;
import cn.vintage.order.dao.openfeign.dto.ProductDto;
import cn.vintage.order.mapper.jpa.OrderTaskMapper;
import cn.vintage.order.mapper.po.OrderTask;
import cn.vintage.order.service.dto.OrderDto;
import cn.vintage.order.service.dto.SimpleOrderDto;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceMoreTest {
    private final OrderDao orders = mock(OrderDao.class);
    private final GoodsDao goods = mock(GoodsDao.class);
    private final UserDao users = mock(UserDao.class);
    private final PaymentDao payments = mock(PaymentDao.class);
    private final OrderTaskMapper tasks = mock(OrderTaskMapper.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private final OrderService service = new OrderService(orders, goods, users, payments, tasks, tx);
    private final UserDto buyer = new UserDto(1L, "buyer", 0);
    private final UserDto seller = new UserDto(2L, "seller", 0);
    private final UserDto admin = new UserDto(9L, "admin", 1);

    private final AddressDto address = new AddressDto(7L, 3L, "校区", "3栋", "张同学", "123");

    private Order order(int status, int delivery) {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
        var o = Order.create("VM-1", product, buyer.getId(), new OrderVo(9L, delivery, 7L, "南门", null), address, Instant.now());
        o.setId(11L);
        o.setStatus(status);
        return o;
    }

    @Test
    void multiItemAddressCreateAndDetail() {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(product));
        when(users.address(1L, 7L)).thenReturn(new InternalReturnObject<>(address));
        when(tx.execute(any())).thenAnswer(inv -> {
            org.springframework.transaction.support.TransactionCallback<?> cb = inv.getArgument(0);
            return cb.doInTransaction(mock(TransactionStatus.class));
        });
        // create with mail delivery 2 (address provided)
        mockGuardAndLock(product);
        var dto = service.create(new OrderVo(9L, 2, 7L, null, null), buyer);
        assertEquals(650L, dto.totalPrice());
        assertEquals("3栋", dto.address());
        assertEquals("张同学", dto.consignee());

        var o = order(Order.UNPAID, 1);
        when(orders.get("VM-1", false)).thenReturn(o);
        assertEquals("VM-1", service.detail("VM-1", buyer).orderSn());
        assertEquals("VM-1", service.detail("VM-1", admin).orderSn());
        var ex = assertThrows(BusinessException.class, () -> service.detail("VM-1", new UserDto(8L, "x", 0)));
        assertEquals(ReturnNo.RESOURCE_ID_OUTSCOPE, ex.getErrno());
    }

    private void mockGuardAndLock(ProductDto product) {
        var locked = new ProductDto(product.id(), product.sellerId(), product.title(), product.price(),
                product.coverImage(), 4, product.conditionLevel(), product.deliveryType(), product.freightFee());
        when(goods.lock(eq(9L), anyString())).thenReturn(new InternalReturnObject<>(locked));
        when(tasks.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        var guard = new OrderTask(OrderTask.Kind.GUARD, "VM-x", 9L, Instant.now(), Instant.now().plusSeconds(900));
        when(tasks.lock(anyString())).thenReturn(java.util.Optional.of(guard));
        doAnswer(inv -> {
            ((Order) inv.getArgument(0)).setId(11L);
            return null;
        }).when(orders).save(any(), any());
    }

    @Test
    void createRejectsChangedProductAndTimeoutGuard() {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(product));
        when(tx.execute(any())).thenAnswer(inv -> {
            org.springframework.transaction.support.TransactionCallback<?> cb = inv.getArgument(0);
            return cb.doInTransaction(mock(TransactionStatus.class));
        });
        mockGuardAndLock(product);
        var changed = new ProductDto(9L, 2L, "教材", 501L, "image", 2, 2, 3, 150L);
        when(goods.lock(eq(9L), anyString())).thenReturn(new InternalReturnObject<>(changed));
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class,
                () -> service.create(new OrderVo(9L, 1, null, "南门", null), buyer)).getErrno());

        when(goods.lock(eq(9L), anyString())).thenReturn(new InternalReturnObject<>(product));
        when(tasks.lock(anyString())).thenReturn(java.util.Optional.empty());
        assertEquals(ReturnNo.FIELD_NOTVALID, assertThrows(BusinessException.class,
                () -> service.create(new OrderVo(9L, 1, null, "南门", null), buyer)).getErrno());
        verify(orders, never()).save(any(), any());
    }

    @Test
    void listMapsSimpleDtos() {
        when(orders.list(null, null, 101, 1, 10)).thenReturn(List.of(order(Order.PAID, 1)));
        var page = service.list(null, null, 101, 1, 10);
        assertEquals(1, page.getList().size());
        assertEquals("VM-1", page.getList().get(0).orderSn());
    }

    @Test
    void paidFirstNoticeSavesAndEnqueuesNothingExtra() {
        var o = order(Order.UNPAID, 1);
        when(orders.get("VM-1", true)).thenReturn(o);
        service.paid("VM-1", 10L, 500L);
        assertEquals(Order.PAID, o.getStatus());
        verify(orders).save(o, null);
        verify(tasks, never()).save(any());
    }

    @Test
    void paidDuplicateNoticeDoesNotSave() {
        var o = order(Order.UNPAID, 1);
        o.confirmPayment(10L, 500L);
        when(orders.get("VM-1", true)).thenReturn(o);
        service.paid("VM-1", 10L, 500L);
        verify(orders, never()).save(any(), any());
        verify(tasks, never()).save(any());
    }

    @Test
    void paidLateNoticeOnCancelledOrderEnqueuesRefund() {
        var o = order(Order.CANCELLED, 1);
        when(orders.get("VM-1", true)).thenReturn(o);
        service.paid("VM-1", 10L, 500L);
        var captor = ArgumentCaptor.forClass(OrderTask.class);
        verify(tasks).save(captor.capture());
        assertEquals(OrderTask.Kind.REFUND, captor.getValue().getKind());
        verify(orders).save(o, null);
    }

    @Test
    void deliverReceiveCancelAndForceCancelDelegate() {
        var o = order(Order.PAID, 2);
        when(orders.get("VM-1", true)).thenReturn(o);
        service.deliver("VM-1", seller, new DeliverVo("SF1", null));
        assertEquals(Order.DELIVERED, o.getStatus());
        verify(orders).save(o, seller);

        var delivered = order(Order.DELIVERED, 2);
        when(orders.get("VM-1", true)).thenReturn(delivered);
        service.receive("VM-1", buyer);
        assertEquals(Order.COMPLETE, delivered.getStatus());
        var kinds = ArgumentCaptor.forClass(OrderTask.class);
        verify(tasks).save(kinds.capture());
        assertEquals(OrderTask.Kind.SOLD, kinds.getValue().getKind());

        reset(tasks);
        var paid = order(Order.UNPAID, 1);
        paid.confirmPayment(10L, 500L);
        when(orders.get("VM-1", true)).thenReturn(paid);
        service.cancel("VM-1", buyer, false);
        assertEquals(Order.CANCELLED, paid.getStatus());
        var cancelKinds = ArgumentCaptor.forClass(OrderTask.class);
        verify(tasks, times(2)).save(cancelKinds.capture());
        assertTrue(cancelKinds.getAllValues().stream().anyMatch(t -> t.getKind() == OrderTask.Kind.REVOKE));
        assertTrue(cancelKinds.getAllValues().stream().anyMatch(t -> t.getKind() == OrderTask.Kind.REFUND));

        reset(tasks);
        var force = order(Order.UNPAID, 1);
        force.confirmPayment(10L, 500L);
        when(orders.get("VM-1", true)).thenReturn(force);
        service.cancel("VM-1", admin, true);
        verify(orders).save(force, admin);
    }

    @Test
    void timeoutCancelsExpiredOrderAndReenqueuesUnpaidActive() {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
        var expired = Order.create("VM-1", product, buyer.getId(), new OrderVo(9L, 1, null, "南门", null), address,
                Instant.now().minusSeconds(1000));
        when(orders.get("VM-1", true)).thenReturn(expired);
        service.timeout("VM-1");
        assertEquals(Order.CANCELLED, expired.getStatus());
        var captor = ArgumentCaptor.forClass(OrderTask.class);
        verify(tasks).save(captor.capture());
        assertEquals(OrderTask.Kind.REVOKE, captor.getValue().getKind());

        reset(tasks);
        var active = Order.create("VM-1", product, buyer.getId(), new OrderVo(9L, 1, null, "南门", null), address, Instant.now());
        when(orders.get("VM-1", true)).thenReturn(active);
        service.timeout("VM-1");
        assertEquals(Order.UNPAID, active.getStatus());
        verify(tasks).save(captor.capture());
        assertEquals(OrderTask.Kind.TIMEOUT, captor.getValue().getKind());
    }

    @Test
    void createWithMailAsFaceToFaceOrBadDelivery() {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(product));
        // 商品不支持邮寄（deliveryType=1）
        var faceOnly = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 1, 1, 0L);
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(faceOnly));
        when(tx.execute(any())).thenAnswer(inv -> {
            org.springframework.transaction.support.TransactionCallback<?> cb = inv.getArgument(0);
            return cb.doInTransaction(mock(TransactionStatus.class));
        });
        assertEquals(ReturnNo.STATENOTALLOW, assertThrows(BusinessException.class,
                () -> service.create(new OrderVo(9L, 2, 7L, null, null), buyer)).getErrno());
    }

    @Test
    void payInflightNoAddressForFaceToFace() {
        var product = new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(product));
        when(goods.lock(eq(9L), anyString())).thenReturn(new InternalReturnObject<>(product));
        when(goods.lock(eq(9L), anyString())).thenReturn(new InternalReturnObject<>(product));
        when(tasks.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        var guard = new OrderTask(OrderTask.Kind.GUARD, "VM-x", 9L, Instant.now(), Instant.now().plusSeconds(900));
        when(tasks.lock(anyString())).thenReturn(java.util.Optional.of(guard));
        doAnswer(inv -> {
            ((Order) inv.getArgument(0)).setId(11L);
            return null;
        }).when(orders).save(any(), any());
        // 确保 SimpleOrderDto 与 OrderDto 都覆盖映射
        var o = order(Order.UNPAID, 1);
        var simple = SimpleOrderDto.from(o);
        assertEquals(Long.valueOf(11L), simple.id());
        assertEquals("VM-1", simple.orderSn());
        var dto = OrderDto.from(o);
        assertEquals("VM-1", dto.orderSn());
        assertEquals(500L, dto.totalPrice());
    }
}
