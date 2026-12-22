package cn.vintage.goods.service;

import cn.vintage.goods.dao.ProductDao;
import cn.vintage.goods.mapper.jpa.OrderEventPoMapper;
import cn.vintage.goods.mapper.po.OrderEventPo;
import cn.vintage.goods.service.listener.OrderEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderStockService {
    private final ProductDao products;
    private final OrderEventPoMapper events;

    @Transactional
    public void apply(OrderEvent message, boolean revoke) {
        message.validate();
        var product = products.lockIncludingDeleted(message.productId());
        var existing = events.findById(message.orderSn());
        if (existing.isPresent()) {
            var event = existing.get();
            if (!event.getProductId().equals(message.productId())) throw new IllegalArgumentException("订单关联商品不一致");
            if (!revoke || event.isRevoked()) return;
            product.restoreQuantity();
            products.save(product, null);
            event.setRevoked(true);
        } else {
            if (!revoke) {
                product.deductQuantity();
                products.save(product, null);
            }
            var event = new OrderEventPo();
            event.setOrderSn(message.orderSn());
            event.setProductId(message.productId());
            event.setRevoked(revoke);
            events.save(event);
        }
    }
}
