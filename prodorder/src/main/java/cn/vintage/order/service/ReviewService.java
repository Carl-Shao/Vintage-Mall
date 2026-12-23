package cn.vintage.order.service;

import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.ReviewVo;
import cn.vintage.order.dao.OrderDao;
import cn.vintage.order.dao.ReviewDao;
import cn.vintage.order.dao.bo.Review;
import cn.vintage.order.service.dto.ReviewDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final OrderDao orders;
    private final ReviewDao reviews;

    @Transactional
    public ReviewDto create(Long orderId, UserDto actor, ReviewVo vo) {
        var order = orders.lockById(orderId);
        var review = Review.create(order, actor, vo.rating(), vo.content());
        return ReviewDto.from(reviews.insert(review, actor));
    }

    @Transactional(readOnly = true)
    public PageDto<ReviewDto> received(Long userId, int page, int pageSize) {
        var list = reviews.received(userId, page, pageSize).stream().map(ReviewDto::from).toList();
        return new PageDto<>(list, page, pageSize);
    }
}
