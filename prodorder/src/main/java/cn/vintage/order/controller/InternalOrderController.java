package cn.vintage.order.controller;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/orders")
@RequiredArgsConstructor
public class InternalOrderController {
    private final OrderService orders;

    @PostMapping("/{orderSn}/paid")
    public InternalReturnObject<Void> paid(@PathVariable String orderSn, @RequestParam Long paymentId, @RequestParam long amount) {
        orders.paid(orderSn, paymentId, amount);
        return new InternalReturnObject<>();
    }
}
