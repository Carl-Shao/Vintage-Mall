package cn.vintage.payment.controller;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.payment.service.OrderSettlement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/orders/{sn:VM-[a-f0-9]+}")
public class OrderSettlementController {
    private final OrderSettlement settlement;
    public record Request(@NotNull @Positive Long buyerId, @NotNull @PositiveOrZero Long amount,
                          @NotNull LocalDateTime timeEnd) {}
    public record Receipt(long id) {}

    @PostMapping("/payment")
    public InternalReturnObject<Receipt> pay(@PathVariable String sn, @Valid @RequestBody Request request) {
        return new InternalReturnObject<>(new Receipt(settlement.start(sn, request.buyerId(), request.amount(), request.timeEnd())));
    }

    @PostMapping("/refund")
    public InternalReturnObject<Void> refund(@PathVariable String sn, @RequestParam long amount) {
        settlement.refund(sn, amount);
        return new InternalReturnObject<>();
    }
}
