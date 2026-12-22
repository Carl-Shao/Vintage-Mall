package cn.vintage.order.controller;

import cn.vintage.core.aop.*;
import cn.vintage.core.model.*;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.controller.vo.*;
import cn.vintage.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value="/orders", produces="application/json;charset=UTF-8")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orders;

    @Audit @PostMapping
    public ReturnObject create(@LoginUser UserDto user, @Valid @RequestBody OrderVo vo) {
        return new ReturnObject(ReturnNo.CREATED, orders.create(vo, user));
    }

    @Audit @GetMapping("/bought")
    public ReturnObject bought(@LoginUser UserDto user, @RequestParam(required=false) Integer status,
                               @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="10") int pageSize) {
        return new ReturnObject(orders.list(user.getId(), null, status, page, pageSize));
    }

    @Audit @GetMapping("/sold")
    public ReturnObject sold(@LoginUser UserDto user, @RequestParam(required=false) Integer status,
                             @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="10") int pageSize) {
        return new ReturnObject(orders.list(null, user.getId(), status, page, pageSize));
    }

    @Audit @GetMapping("/{sn}")
    public ReturnObject detail(@PathVariable String sn, @LoginUser UserDto user) { return new ReturnObject(orders.detail(sn, user)); }

    @Audit @PostMapping("/{sn}/payment")
    public ReturnObject pay(@PathVariable String sn, @LoginUser UserDto user) { return new ReturnObject(orders.pay(sn, user)); }

    @Audit @PutMapping("/{sn}/deliver")
    public ReturnObject deliver(@PathVariable String sn, @LoginUser UserDto user, @Valid @RequestBody DeliverVo vo) {
        orders.deliver(sn, user, vo);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit @PutMapping("/{sn}/receipt")
    public ReturnObject receive(@PathVariable String sn, @LoginUser UserDto user) {
        orders.receive(sn, user);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit @PutMapping("/{sn}/cancel")
    public ReturnObject cancel(@PathVariable String sn, @LoginUser UserDto user) {
        orders.cancel(sn, user, false);
        return new ReturnObject(ReturnNo.OK);
    }
}
