package cn.vintage.goods.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.goods.dao.ProductDao;
import cn.vintage.goods.mapper.jpa.OrderEventPoMapper;
import cn.vintage.goods.mapper.po.OrderEventPo;
import cn.vintage.goods.service.dto.SimpleProductDto;
import cn.vintage.goods.service.listener.OrderEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderStockService {
    private final ProductDao products;
    private final OrderEventPoMapper events;

    public SimpleProductDto reserve(OrderEvent request) {
        request.validate();
        var product = products.lockIncludingDeleted(request.productId());
        var event = find(request);
        if (event == null) {
            product.reserve();
            products.save(product, null);
            record(request, false);
        } else if (event.isRevoked()) {
            throw new BusinessException(ReturnNo.STATENOTALLOW, "订单锁定已撤销");
        }
        return product.summary();
    }

    public void complete(OrderEvent request) {
        request.validate();
        var product = products.lockIncludingDeleted(request.productId());
        var event = find(request);
        if (event == null || event.isRevoked()) throw new BusinessException(ReturnNo.STATENOTALLOW, "订单未锁定该商品");
        product.completeSale();
        products.save(product, null);
    }

    public void revoke(OrderEvent request) {
        request.validate();
        var product = products.lockIncludingDeleted(request.productId());
        var event = find(request);
        if (event == null) {
            record(request, true);
        } else if (!event.isRevoked()) {
            product.restoreQuantity();
            products.save(product, null);
            event.setRevoked(true);
        }
    }

    private OrderEventPo find(OrderEvent request) {
        var event = events.findById(request.orderSn()).orElse(null);
        if (event != null && !event.getProductId().equals(request.productId())) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "订单关联商品不一致");
        }
        return event;
    }

    private void record(OrderEvent request, boolean revoked) {
        var event = new OrderEventPo();
        event.setOrderSn(request.orderSn());
        event.setProductId(request.productId());
        event.setRevoked(revoked);
        events.save(event);
    }
}
