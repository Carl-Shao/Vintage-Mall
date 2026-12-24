package cn.vintage.order.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.*;
import cn.vintage.order.dao.openfeign.dto.*;
import lombok.Getter;
import lombok.Setter;
import java.time.*;

@Getter @Setter
public class Order {
    public static final int UNPAID = 101, PAID = 201, DELIVERED = 301, COMPLETE = 401, CANCELLED = 501;
    private Long id;
    private String orderSn;
    private Long buyerId;
    private Long sellerId;
    private Long productId;
    private String productName;
    private String productImage;
    private Integer conditionLevel;
    private Integer deliveryType;
    private String consignee;
    private Long regionId;
    private String regionName;
    private String address;
    private String mobile;
    private Long goodsPrice;
    private Long expressFee;
    private Long totalPrice;
    private String message;
    private Integer status;
    private String trackingNo;
    private String handoffNote;
    private Long paymentId;
    private Instant gmtCreate;

    public static void validateProduct(ProductDto p, OrderVo vo, Long buyer, int expectedStatus) {
        if (!vo.productId().equals(p.id()) || p.status() != expectedStatus) throw state("商品不可购买");
        if (buyer.equals(p.sellerId())) throw state("不能购买自己的商品");
        if (vo.deliveryType() != 1 && vo.deliveryType() != 2 ||
                (p.deliveryType() != 3 && p.deliveryType() != vo.deliveryType())) throw state("商品不支持此交付方式");
        if (p.price() == null || p.price() < 0 || p.freightFee() < 0) throw state("商品金额无效");
    }

    public static Order create(String sn, ProductDto p, Long buyer, OrderVo vo, AddressDto destination, Instant now) {
        return create(sn, p, buyer, vo, destination, now, 2);
    }

    public static Order create(String sn, ProductDto p, Long buyer, OrderVo vo, AddressDto destination, Instant now,
                               int expectedProductStatus) {
        validateProduct(p, vo, buyer, expectedProductStatus);
        Order o = new Order();
        o.orderSn = sn;
        o.buyerId = buyer;
        o.sellerId = p.sellerId();
        o.productId = p.id();
        o.productName = p.title();
        o.productImage = p.coverImage();
        o.conditionLevel = p.conditionLevel();
        o.goodsPrice = p.price();
        o.deliveryType = vo.deliveryType();
        o.expressFee = o.deliveryType == 1 ? 0L : p.freightFee();
        o.totalPrice = Math.addExact(o.goodsPrice, o.expressFee);
        o.message = vo.message();
        o.gmtCreate = now;
        o.status = UNPAID;
        if (o.deliveryType == 1) {
            if (vo.place() == null || vo.place().isBlank()) throw invalid("请填写面交地点");
            o.address = vo.place();
        } else {
            if (destination == null || !destination.id().equals(vo.addressId())) throw invalid("收货地址无效");
            o.regionId = destination.regionId();
            o.regionName = destination.regionName();
            o.address = destination.addressDetail();
            o.consignee = destination.consignee();
            o.mobile = destination.mobile();
        }
        return o;
    }

    public Instant expiresAt() { return gmtCreate.plus(Duration.ofMinutes(15)); }

    public void checkReader(UserDto actor) {
        if (!Integer.valueOf(1).equals(actor.getUserLevel())) checkParticipant(actor);
    }

    private void checkParticipant(UserDto actor) {
        if (!buyerId.equals(actor.getId()) && !sellerId.equals(actor.getId())) throw forbidden();
    }

    public void checkPayer(UserDto actor, Instant now) {
        if (!buyerId.equals(actor.getId())) throw forbidden();
        if (status != UNPAID || !now.isBefore(expiresAt())) throw state("订单已关闭支付");
    }

    // 返回 true 表示首个有效的支付通知；迟到的收款由 Service 登记全额退款。
    public boolean confirmPayment(Long payId, long amount) {
        if (payId == null || payId <= 0 || totalPrice != amount) throw invalid("支付流水或金额不匹配");
        if (paymentId != null) {
            if (!paymentId.equals(payId)) throw invalid("订单已关联其他支付流水");
            return false;
        }
        if (status != UNPAID && status != CANCELLED) throw state("订单当前不可确认支付");
        paymentId = payId;
        if (status == UNPAID) status = PAID;
        return true;
    }

    public void deliver(UserDto actor, DeliverVo vo) {
        if (!sellerId.equals(actor.getId())) throw forbidden();
        if (status != PAID) throw state("只有已付款订单可交付");
        if (deliveryType == 2 && (vo.trackingNo() == null || vo.trackingNo().isBlank())) throw invalid("邮寄需填写快递单号");
        trackingNo = deliveryType == 2 ? vo.trackingNo() : null;
        handoffNote = vo.handoffNote();
        status = DELIVERED;
    }

    public void confirmReceipt(UserDto actor) {
        if (!buyerId.equals(actor.getId())) throw forbidden();
        if (status != DELIVERED) throw state("只有已交付订单可确认收货");
        status = COMPLETE;
    }

    public boolean cancel(UserDto actor) { checkParticipant(actor); return cancel(); }

    public boolean forceCancel(UserDto admin) {
        if (!Integer.valueOf(1).equals(admin.getUserLevel())) throw forbidden();
        return cancel();
    }

    public boolean timeout(Instant now) {
        return status == UNPAID && !now.isBefore(expiresAt()) && cancel();
    }

    private boolean cancel() {
        if (status == CANCELLED) return false;
        if (status != UNPAID && status != PAID) throw state("当前状态不能取消订单");
        status = CANCELLED;
        return true;
    }

    private static BusinessException state(String msg) { return new BusinessException(ReturnNo.STATENOTALLOW, msg); }
    private static BusinessException invalid(String msg) { return new BusinessException(ReturnNo.FIELD_NOTVALID, msg); }
    private static BusinessException forbidden() { return new BusinessException(ReturnNo.RESOURCE_ID_OUTSCOPE, "无权操作该订单"); }
}
