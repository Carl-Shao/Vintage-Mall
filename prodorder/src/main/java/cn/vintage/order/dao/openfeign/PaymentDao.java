package cn.vintage.order.dao.openfeign;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.order.dao.openfeign.dto.PayTransDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;

@FeignClient("payment-service")
public interface PaymentDao {
    record PayRequest(Long buyerId, Long amount, LocalDateTime timeEnd) {}

    @PostMapping("/internal/orders/{sn}/payment")
    InternalReturnObject<PayTransDto> pay(@PathVariable("sn") String sn, @RequestBody PayRequest request);
    @PostMapping("/internal/orders/{sn}/refund")
    InternalReturnObject<Void> refund(@PathVariable("sn") String sn, @RequestParam("amount") long amount);
}
