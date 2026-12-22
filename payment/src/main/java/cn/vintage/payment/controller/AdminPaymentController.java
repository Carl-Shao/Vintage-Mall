//School of Informatics Xiamen University, GPL-3.0 license
package cn.vintage.payment.controller;

import cn.vintage.core.aop.Audit;
import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.aop.RequireAdmin;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.service.ChannelService;
import cn.vintage.payment.service.PaymentService;
import cn.vintage.payment.service.RefundService;
import cn.vintage.payment.service.dto.FullPayTransDto;
import cn.vintage.payment.service.dto.RefundTransDto;
import cn.vintage.payment.service.dto.SimpleRefundDto;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 管理人员的接口 (C2C 精简版: 无用户渠道签约、无分账、无台账; 路径不再带 /users/{userId})
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(produces = "application/json;charset=UTF-8")
public class AdminPaymentController {

    private final PaymentService paymentService;
    private final RefundService refundService;
    private final ChannelService channelService;

    @Audit
    @RequireAdmin
    @PutMapping("/channels/{id}/valid")
    public ReturnObject updateChannelValid(@PathVariable("id") Long channelId,
                                           @LoginUser UserDto user) {
        return channelService.updateChannelStatus(channelId, Channel.VALID, user);
    }

    @Audit
    @RequireAdmin
    @PutMapping("/channels/{id}/invalid")
    public ReturnObject updateChannelInvalid(@PathVariable("id") Long channelId,
                                             @LoginUser UserDto user) {
        return channelService.updateChannelStatus(channelId, Channel.INVALID, user);
    }

    @GetMapping("/refunds/{id}")
    @Audit
    @RequireAdmin
    public ReturnObject findRefundById(@PathVariable Long id, @LoginUser UserDto user) {
        RefundTransDto refundDto = refundService.findRefundById(id);
        return new ReturnObject(refundDto);
    }

    @GetMapping("/payments/{id}/refunds")
    @Audit
    @RequireAdmin
    public ReturnObject retrieveRefunds(@PathVariable Long id, @LoginUser UserDto user,
                                        @RequestParam(required = false, defaultValue = "1") Integer page,
                                        @RequestParam(required = false, defaultValue = "10") Integer pageSize) {
        PageDto<SimpleRefundDto> pageDto = paymentService.retrieveRefunds(id, page, pageSize);
        return new ReturnObject(pageDto);
    }

    @GetMapping("/channels/{id}/payments")
    @Audit
    @RequireAdmin
    public ReturnObject retrievePayments(@PathVariable("id") Long channelId, @LoginUser UserDto user,
                                         @RequestParam(required = false) String transNo,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime beginTime,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
                                         @RequestParam(required = false, defaultValue = "1") Integer page,
                                         @RequestParam(required = false, defaultValue = "10") Integer pageSize) {
        PageDto<FullPayTransDto> pageDto = paymentService.retrievePayments(channelId, transNo, beginTime, endTime, page, pageSize);
        return new ReturnObject(pageDto);
    }
}
