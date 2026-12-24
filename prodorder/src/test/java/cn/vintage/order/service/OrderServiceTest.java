package cn.vintage.order.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.OrderVo;
import cn.vintage.order.dao.OrderDao;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.dao.openfeign.GoodsDao;
import cn.vintage.order.dao.openfeign.PaymentDao;
import cn.vintage.order.dao.openfeign.UserDao;
import cn.vintage.order.dao.openfeign.dto.AddressDto;
import cn.vintage.order.dao.openfeign.dto.PayTransDto;
import cn.vintage.order.dao.openfeign.dto.ProductDto;
import cn.vintage.order.mapper.jpa.OrderTaskMapper;
import cn.vintage.order.mapper.po.OrderTask;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {
    private final OrderDao orders = mock(OrderDao.class);
    private final GoodsDao goods = mock(GoodsDao.class);
    private final UserDao users = mock(UserDao.class);
    private final PaymentDao payments = mock(PaymentDao.class);
    private final OrderTaskMapper tasks = mock(OrderTaskMapper.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private final OrderService service = new OrderService(orders, goods, users, payments, tasks, tx);
    private final UserDto buyer = new UserDto(1L, "buyer", 0);

    private ProductDto product() {
        return new ProductDto(9L, 2L, "教材", 500L, "image", 2, 2, 3, 150L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void mailOrderWithoutAddressAndFaceDeliveryWithoutPlaceAreRejected() {
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(product()));

        var mail = assertThrows(BusinessException.class,
                () -> service.create(new OrderVo(9L, 2, null, null, null), buyer));
        assertEquals(ReturnNo.FIELD_NOTVALID, mail.getErrno());

        var face = assertThrows(BusinessException.class,
                () -> service.create(new OrderVo(9L, 1, null, null, null), buyer));
        assertEquals(ReturnNo.FIELD_NOTVALID, face.getErrno());
        verify(tasks, never()).saveAndFlush(any());
    }

    private ProductDto lockedProduct() {
        return new ProductDto(9L, 2L, "教材", 500L, "image", 4, 2, 3, 150L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createLocksProductRevalidatesAndEnqueuesTimeout() {
        var product = product();
        var locked = lockedProduct();
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(product));
        when(goods.lock(eq(9L), anyString())).thenReturn(new InternalReturnObject<>(locked));
        when(tasks.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        var guard = new OrderTask(OrderTask.Kind.GUARD, "VM-x", 9L, Instant.now(), Instant.now().plusSeconds(900));
        when(tasks.lock(anyString())).thenReturn(Optional.of(guard));
        when(tx.execute(any())).thenAnswer(inv -> {
            TransactionCallback<?> callback = inv.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

        var dto = service.create(new OrderVo(9L, 1, null, "南门", null), buyer);

        assertTrue(dto.orderSn().startsWith("VM-"));
        assertEquals(500L, dto.totalPrice());
        verify(orders).save(any(Order.class), eq(buyer));
        var kinds = ArgumentCaptor.forClass(OrderTask.class);
        verify(tasks, times(1)).save(kinds.capture());
        assertTrue(kinds.getAllValues().stream().anyMatch(t -> t.getKind() == OrderTask.Kind.TIMEOUT));
        verify(tasks).delete(guard);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createStillRejectsOnSaleProductReturnedAfterLock() {
        var product = product();
        when(goods.find(9L)).thenReturn(new InternalReturnObject<>(product));
        when(goods.lock(eq(9L), anyString())).thenReturn(new InternalReturnObject<>(product));
        when(tasks.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        var guard = new OrderTask(OrderTask.Kind.GUARD, "VM-x", 9L, Instant.now(), Instant.now().plusSeconds(900));
        when(tasks.lock(anyString())).thenReturn(Optional.of(guard));
        when(tx.execute(any())).thenAnswer(inv -> {
            TransactionCallback<?> callback = inv.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

        var ex = assertThrows(BusinessException.class,
                () -> service.create(new OrderVo(9L, 1, null, "南门", null), buyer));
        assertEquals(ReturnNo.STATENOTALLOW, ex.getErrno());
        verify(orders, never()).save(any(Order.class), any());
    }

    @Test
    void payDelegatesToPaymentServiceForBuyer() {
        var product = product();
        var address = new AddressDto(7L, 3L, "校区", "3栋", "张同学", "123");
        var order = Order.create("VM-1", product, buyer.getId(),
                new OrderVo(9L, 1, null, "南门", null), address, Instant.now());
        when(orders.get("VM-1", true)).thenReturn(order);
        when(payments.pay(eq("VM-1"), any())).thenReturn(new InternalReturnObject<>(new PayTransDto(77L)));

        var result = service.pay("VM-1", buyer);

        assertEquals(Long.valueOf(77L), result.id());
        var captor = ArgumentCaptor.forClass(PaymentDao.PayRequest.class);
        verify(payments).pay(eq("VM-1"), captor.capture());
        assertEquals(Long.valueOf(buyer.getId()), captor.getValue().buyerId());
        assertEquals(500L, captor.getValue().amount());
    }

    @Test
    void latePaymentOnTimedOutOrderEnqueuesRevokeAndRefund() {
        var address = new AddressDto(7L, 3L, "校区", "3栋", "张同学", "123");
        var order = Order.create("VM-2", product(), buyer.getId(),
                new OrderVo(9L, 1, null, "南门", null), address, Instant.now().minusSeconds(960));
        when(orders.get("VM-2", true)).thenReturn(order);

        service.paid("VM-2", 10L, 500L);

        assertEquals(Order.CANCELLED, order.getStatus());
        var kinds = ArgumentCaptor.forClass(OrderTask.class);
        verify(tasks, times(2)).save(kinds.capture());
        assertTrue(kinds.getAllValues().stream().anyMatch(t -> t.getKind() == OrderTask.Kind.REVOKE));
        assertTrue(kinds.getAllValues().stream().anyMatch(t -> t.getKind() == OrderTask.Kind.REFUND));
        verify(orders).save(order, null);
    }
}
