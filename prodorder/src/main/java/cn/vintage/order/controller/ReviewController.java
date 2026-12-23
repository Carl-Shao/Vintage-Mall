package cn.vintage.order.controller;

import cn.vintage.core.aop.Audit;
import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.ReviewVo;
import cn.vintage.order.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(produces = "application/json;charset=UTF-8")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviews;

    @Audit
    @PostMapping("/orders/{id}/review")
    public ReturnObject create(@PathVariable Long id, @LoginUser UserDto user, @Valid @RequestBody ReviewVo vo) {
        return new ReturnObject(ReturnNo.CREATED, reviews.create(id, user, vo));
    }

    @GetMapping("/users/{userId}/reviews")
    public ReturnObject received(@PathVariable Long userId, @RequestParam(defaultValue = "1") int page,
                                 @RequestParam(defaultValue = "10") int pageSize) {
        return new ReturnObject(reviews.received(userId, page, pageSize));
    }
}
