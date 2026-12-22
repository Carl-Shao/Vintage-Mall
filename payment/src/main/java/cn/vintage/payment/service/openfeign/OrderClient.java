package cn.vintage.payment.service.openfeign;

import cn.vintage.core.model.InternalReturnObject;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient("prodorder-service")
public interface OrderClient {
    @PostMapping("/internal/orders/{sn}/paid")
    InternalReturnObject<Void> paid(@PathVariable("sn") String sn, @RequestParam("paymentId") long paymentId,
                                   @RequestParam("amount") long amount);
}
