package cn.vintage.goods.service.listener;

public record OrderEvent(String orderSn, Long productId) {
    public void validate() {
        if (orderSn == null || orderSn.isBlank() || orderSn.length() > 64 || productId == null || productId <= 0) {
            throw new IllegalArgumentException("订单消息须包含 orderSn 和 productId");
        }
    }
}
