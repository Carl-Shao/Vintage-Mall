package cn.vintage.goods.controller;

import cn.vintage.core.model.*;
import cn.vintage.goods.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import cn.vintage.core.util.JwtHelper;
import cn.vintage.core.exception.BusinessException;

@RestController
@RequiredArgsConstructor
@RequestMapping(produces = "application/json;charset=UTF-8")
public class UnAuthorizedController {
    private final CategoryService categories;
    private final ProductService products;
    private final JwtHelper jwt;

    @GetMapping("/categories")
    public ReturnObject tree() {
        return new ReturnObject(categories.getTree());
    }

    @GetMapping("/products")
    public ReturnObject list(@RequestParam(required = false) Long sellerId,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(required = false) String keyword,
                             @RequestParam(required = false) Long minPrice,
                             @RequestParam(required = false) Long maxPrice,
                             @RequestParam(required = false) Integer conditionLevel,
                             @RequestParam(required = false) Integer deliveryType,
                             @RequestParam(defaultValue = "newest") String sort,
                             @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "10") int pageSize) {
        return new ReturnObject(products.list(sellerId, categoryId, keyword, minPrice, maxPrice,
                conditionLevel, deliveryType, sort, page, pageSize, true));
    }

    @GetMapping("/products/{id}")
    public ReturnObject detail(@PathVariable Long id, @RequestHeader(value = "authorization", required = false) String token) {
        Long viewer = null;
        if (token != null) {
            var claims = jwt.verifyTokenAndGetClaims(token);
            if (claims == null || claims.getUserId() == null) throw new BusinessException(ReturnNo.AUTH_INVALID_JWT);
            viewer = claims.getUserId();
        }
        return new ReturnObject(products.detail(id, viewer));
    }
}
