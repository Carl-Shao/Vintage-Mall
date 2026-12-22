package cn.vintage.goods.controller;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.goods.service.ProductService;
import cn.vintage.goods.service.dto.SimpleProductDto;
import cn.vintage.goods.service.OrderStockService;
import cn.vintage.goods.service.listener.OrderEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/internal", produces = "application/json;charset=UTF-8")
public class InternalGoodsController {
    private final ProductService products;

    private final OrderStockService stock;

    @PostMapping("/products/{id}/lock")
    public InternalReturnObject<SimpleProductDto> lock(@PathVariable Long id, @RequestParam String orderSn) {
        return new InternalReturnObject<>(stock.reserve(new OrderEvent(orderSn, id)));
    }

    @PostMapping("/products/{id}/sold")
    public InternalReturnObject<Void> sold(@PathVariable Long id, @RequestParam String orderSn) {
        stock.complete(new OrderEvent(orderSn, id));
        return new InternalReturnObject<>();
    }

    @GetMapping("/products/{id}")
    public InternalReturnObject<SimpleProductDto> product(@PathVariable Long id) {
        return new InternalReturnObject<>(products.internal(id));
    }
}
