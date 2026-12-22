package cn.vintage.order.controller;

import cn.vintage.core.aop.*;
import cn.vintage.core.model.*;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value="/admin/orders", produces="application/json;charset=UTF-8")
@RequiredArgsConstructor
public class AdminOrderController {
    private final OrderService orders;

    @Audit @RequireAdmin @GetMapping
    public ReturnObject list(@LoginUser UserDto user, @RequestParam(required=false) Integer status,
                             @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="10") int pageSize) {
        return new ReturnObject(orders.list(null, null, status, page, pageSize));
    }

    @Audit @RequireAdmin @PutMapping("/{sn}/cancel")
    public ReturnObject cancel(@LoginUser UserDto admin, @PathVariable String sn) {
        orders.cancel(sn, admin, true);
        return new ReturnObject(ReturnNo.OK);
    }
}
