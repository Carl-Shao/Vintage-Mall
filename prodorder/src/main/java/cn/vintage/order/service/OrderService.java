package cn.vintage.order.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.*;
import cn.vintage.order.controller.vo.*;
import cn.vintage.order.dao.OrderDao;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.dao.openfeign.*;
import cn.vintage.order.dao.openfeign.dto.*;
import cn.vintage.order.mapper.jpa.OrderTaskMapper;
import cn.vintage.order.mapper.po.OrderTask;
import cn.vintage.order.service.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;
import java.util.UUID;
import static cn.vintage.order.dao.openfeign.Reply.check;
import static cn.vintage.order.mapper.po.OrderTask.Kind.*;

@Service
@RequiredArgsConstructor
public class OrderService {
    private static final int PRODUCT_LOCKED = 4;

    private final OrderDao orders;
    private final GoodsDao goods;
    private final UserDao users;
    private final PaymentDao payments;
    private final OrderTaskMapper tasks;
    private final TransactionTemplate transaction;

    public OrderDto create(OrderVo vo, UserDto buyer) {
        ProductDto before = check(goods.find(vo.productId()));
        Order.validateProduct(before, vo, buyer.getId(), 2);
        if (vo.deliveryType() == 2 && vo.addressId() == null) throw invalid("邮寄需选择收货地址");
        if (vo.deliveryType() == 1 && (vo.place() == null || vo.place().isBlank())) throw invalid("请填写面交地点");
        AddressDto address = vo.deliveryType() == 2 ? check(users.address(buyer.getId(), vo.addressId())) : null;
        String sn = "VM-" + UUID.randomUUID().toString().replace("-", "");
        Instant now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        Instant expires = now.plus(Duration.ofMinutes(15));
        // 先独立提交补偿意图。即使锁定响应丢失或进程退出，也能按同一订单号释放。
        OrderTask guard = tasks.saveAndFlush(new OrderTask(GUARD, sn, vo.productId(), now.plusSeconds(30), expires));
        return transaction.execute(tx -> {
            OrderTask held = tasks.lock(guard.getTaskKey()).orElseThrow(() -> invalid("下单请求已超时"));
            ProductDto locked = check(goods.lock(vo.productId(), sn));
            if (!before.price().equals(locked.price()) || before.freightFee() != locked.freightFee()
                    || !before.sellerId().equals(locked.sellerId())) throw invalid("商品信息已变更，请重新下单");
            Order order = Order.create(sn, locked, buyer.getId(), vo, address, now, PRODUCT_LOCKED);
            orders.save(order, buyer);
            enqueue(TIMEOUT, order);
            tasks.delete(held);
            return OrderDto.from(order);
        });
    }

    public OrderDto detail(String sn, UserDto user) {
        Order order = orders.get(sn, false);
        order.checkReader(user);
        return OrderDto.from(order);
    }

    public PageDto<SimpleOrderDto> list(Long buyer, Long seller, Integer status, int page, int size) {
        return new PageDto<>(orders.list(buyer, seller, status, page, size).stream().map(SimpleOrderDto::from).toList(), page, size);
    }

    @Transactional
    public PayTransDto pay(String sn, UserDto buyer) {
        var order = orders.get(sn, true);
        order.checkPayer(buyer, Instant.now());
        return check(payments.pay(sn, new PaymentDao.PayRequest(buyer.getId(), order.getTotalPrice(),
                LocalDateTime.ofInstant(order.expiresAt(), ZoneId.systemDefault()))));
    }

    @Transactional
    public void paid(String sn, Long payId, long amount) {
        var order = orders.get(sn, true);
        if (order.timeout(Instant.now())) enqueue(REVOKE, order);
        if (order.confirmPayment(payId, amount)) {
            orders.save(order, null);
            if (order.getStatus() == Order.CANCELLED && amount > 0) enqueue(REFUND, order);
        }
    }

    @Transactional
    public void deliver(String sn, UserDto actor, DeliverVo vo) {
        var order = orders.get(sn, true);
        order.deliver(actor, vo);
        orders.save(order, actor);
    }

    @Transactional
    public void receive(String sn, UserDto actor) {
        var order = orders.get(sn, true);
        order.confirmReceipt(actor);
        orders.save(order, actor);
        enqueue(SOLD, order);
    }

    @Transactional
    public void cancel(String sn, UserDto actor, boolean force) {
        var order = orders.get(sn, true);
        if (force ? order.forceCancel(actor) : order.cancel(actor)) cancellation(order, actor);
    }

    @Transactional
    public void timeout(String sn) {
        var order = orders.get(sn, true);
        if (order.timeout(Instant.now())) cancellation(order, null);
        else if (order.getStatus() == Order.UNPAID) enqueue(TIMEOUT, order);
    }

    private void cancellation(Order order, UserDto actor) {
        orders.save(order, actor);
        enqueue(REVOKE, order);
        if (order.getPaymentId() != null && order.getTotalPrice() > 0) enqueue(REFUND, order);
    }

    private void enqueue(OrderTask.Kind kind, Order order) {
        tasks.save(new OrderTask(kind, order.getOrderSn(), order.getProductId(), Instant.now(), order.expiresAt()));
    }

    private static BusinessException invalid(String msg) { return new BusinessException(ReturnNo.FIELD_NOTVALID, msg); }
}
