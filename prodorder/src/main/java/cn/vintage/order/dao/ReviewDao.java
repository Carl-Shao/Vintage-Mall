package cn.vintage.order.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.dao.bo.Review;
import cn.vintage.order.mapper.jpa.OrderPoMapper;
import cn.vintage.order.mapper.jpa.ReviewPoMapper;
import cn.vintage.order.mapper.po.ReviewPo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReviewDao {
    private final ReviewPoMapper reviews;
    private final OrderPoMapper orders;

    public Review insert(Review review, UserDto actor) {
        if (reviews.existsByOrder_IdAndReviewerRole(review.orderId(), review.reviewerRole())) {
            throw new BusinessException(ReturnNo.STATENOTALLOW, "你已经评价过该订单");
        }
        var po = new ReviewPo();
        po.setOrder(orders.getReferenceById(review.orderId()));
        po.setReviewerRole(review.reviewerRole());
        po.setRating(review.rating());
        po.setContent(review.content());
        po.setCreatorId(actor.getId());
        po.setCreatorName(actor.getName());
        po.setGmtCreate(review.gmtCreate());
        po.setGmtModified(review.gmtCreate());
        return domain(reviews.saveAndFlush(po));
    }

    public List<Review> received(Long userId, int page, int pageSize) {
        return reviews.received(userId, PageRequest.of(page - 1, pageSize))
                .stream().map(this::domain).toList();
    }

    private Review domain(ReviewPo po) {
        var order = po.getOrder();
        boolean buyer = po.getReviewerRole() == Review.BUYER;
        return new Review(po.getId(), order.getId(), po.getReviewerRole(),
                buyer ? order.getBuyerId() : order.getSellerId(),
                buyer ? order.getSellerId() : order.getBuyerId(),
                po.getRating(), po.getContent(), po.getGmtCreate());
    }
}
