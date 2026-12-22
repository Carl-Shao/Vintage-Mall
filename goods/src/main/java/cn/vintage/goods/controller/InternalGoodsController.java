package cn.vintage.goods.controller;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.goods.service.ProductService;
import cn.vintage.goods.service.dto.SimpleProductDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/internal", produces = "application/json;charset=UTF-8")
public class InternalGoodsController {
    private final ProductService products;

    @GetMapping("/products/{id}")
    public InternalReturnObject<SimpleProductDto> product(@PathVariable Long id) {
        return new InternalReturnObject<>(products.internal(id));
    }
}
