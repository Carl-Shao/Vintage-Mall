package cn.vintage.order.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;

import java.time.Instant;

public record Review(Long id, Long orderId, byte reviewerRole, Long reviewerId, Long recipientId,
                     byte rating, String content, Instant gmtCreate) {
    public static final byte BUYER = 1;
    public static final byte SELLER = 2;

    public static Review create(Order order, UserDto actor, int rating, String content) {
        Long reviewer = actor.getId();
        boolean buyer = order.getBuyerId().equals(reviewer);
        if (!buyer && !order.getSellerId().equals(reviewer)) {
            throw new BusinessException(ReturnNo.RESOURCE_ID_OUTSCOPE, "只有订单买卖双方可以评价");
        }
        if (order.getStatus() != Order.COMPLETE) {
            throw new BusinessException(ReturnNo.STATENOTALLOW, "只有已完成的订单可以评价");
        }
        if (rating < 1 || rating > 5 || (content != null && content.length() > 1000)) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "评分须为1至5星，正文最多1000字");
        }
        return new Review(null, order.getId(), buyer ? BUYER : SELLER, reviewer,
                buyer ? order.getSellerId() : order.getBuyerId(), (byte) rating, content, Instant.now());
    }
}
