package cn.vintage.order.service.dto;

import cn.vintage.order.dao.bo.Review;

import java.time.Instant;

public record ReviewDto(Long id, Long orderId, byte reviewerRole, Long reviewerId, Long recipientId,
                        byte rating, String content, Instant gmtCreate) {
    public static ReviewDto from(Review review) {
        return new ReviewDto(review.id(), review.orderId(), review.reviewerRole(), review.reviewerId(),
                review.recipientId(), review.rating(), review.content(), review.gmtCreate());
    }
}
