package cn.vintage.order.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.dao.bo.Order;
import cn.vintage.order.mapper.jpa.OrderPoMapper;
import cn.vintage.order.mapper.po.OrderPo;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class OrderDao {
    private final OrderPoMapper orders;

    public Order get(String sn, boolean lock) {
        return (lock ? orders.lock(sn) : orders.findByOrderSnAndDeletedFalse(sn)).map(this::domain)
                .orElseThrow(() -> new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "订单不存在"));
    }

    public Order lockById(Long id) {
        return orders.findByIdAndDeletedFalse(id).map(this::domain)
                .orElseThrow(() -> new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "订单不存在"));
    }

    public void save(Order o, UserDto actor) {
        boolean fresh = o.getId() == null;
        OrderPo po = fresh ? new OrderPo() : orders.getReferenceById(o.getId());
        BeanUtils.copyProperties(o, po);
        if (fresh) {
            po.setCreatorId(actor.getId());
            po.setCreatorName(actor.getName());
        } else if (actor != null) {
            po.setModifierId(actor.getId());
            po.setModifierName(actor.getName());
        }
        o.setId(orders.saveAndFlush(po).getId());
    }

    private Order domain(OrderPo po) {
        var order = new Order();
        BeanUtils.copyProperties(po, order);
        return order;
    }

    public List<Order> list(Long buyer, Long seller, Integer status, int page, int size) {
        return orders.list(buyer, seller, status, PageRequest.of(page - 1, size)).stream().map(this::domain).toList();
    }
}
