package cn.vintage.payment.controller;

import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.StatusDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.payment.controller.vo.AlipayNotifyBodyVo;
import cn.vintage.payment.controller.vo.AlipayNotifyRetVo;
import cn.vintage.payment.controller.vo.AlipayNotifyVo;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.ChannelService;
import cn.vintage.payment.service.PaymentService;
import cn.vintage.payment.service.RefundService;
import cn.vintage.payment.service.dto.PayNotifyDto;
import cn.vintage.payment.service.dto.SimpleChannelDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

@RestController
public class CustomerController {
    private final Logger logger = LoggerFactory.getLogger(CustomerController.class);

    private ChannelService channelService;

    private PaymentService paymentService;

    private RefundService refundService;


    @Autowired
    public CustomerController(ChannelService channelService, PaymentService paymentService, RefundService refundService) {
        this.channelService = channelService;
        this.paymentService = paymentService;
        this.refundService = refundService;
    }

    @GetMapping("/refund/states")
    public ReturnObject retrieveRefundStates() {
        return new ReturnObject(RefundTrans.STATUSNAMES.keySet().stream().map(key -> new StatusDto(key, RefundTrans.STATUSNAMES.get(key))).collect(Collectors.toList()));
    }

    /**
     *获得有效的支付渠道
     */
    @GetMapping("/channels")
    public ReturnObject retrieveChannel(@RequestParam(required = false,defaultValue = "1") Integer page,
                                        @RequestParam(required = false,defaultValue = "10") Integer pageSize) {
        PageDto<SimpleChannelDto> pageDto = channelService.retrieveValidChannel(page, pageSize);
        return new ReturnObject(pageDto);
    }

    @GetMapping("/payments/states")
    public ReturnObject retrievePaymentStates() {
        return paymentService.retrievePaymentStates();
    }

    @PostMapping("/notify/payments/alipay")
    public ReturnObject alipayNotify(@Validated @RequestBody AlipayNotifyVo alipayNotifyVo,
                                     @LoginUser UserDto user) {
        PayNotifyDto payNotifyDto = new PayNotifyDto();
        String status = alipayNotifyVo.getTradeStatus();
        if(status.equals("TRADE_SUCCESS")) {
            payNotifyDto.setStatus(PayTrans.SUCCESS);
        } else if(status.equals("TRADE_CLOSED")) {
            payNotifyDto.setStatus(PayTrans.CANCEL);
        } else {
            payNotifyDto.setStatus(PayTrans.NEW);
        }

        LocalDateTime gmtPayment = LocalDateTime.parse(alipayNotifyVo.getGmtPayment(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        payNotifyDto.setOutTradeNo(alipayNotifyVo.getOutTradeNo());
        payNotifyDto.setTransNo(alipayNotifyVo.getTradeNo());
        payNotifyDto.setSuccessTime(gmtPayment);
        payNotifyDto.setAmount(alipayNotifyVo.getReceiptAmount());

        return paymentService.updatePaymentByNotify(payNotifyDto, user);
    }

    /**
     * 模拟支付宝异步通知入口（alipay 模块经 RocketMQ 后以 Feign 调用此路径）。
     * out_biz_no 不为空为退款通知，按退款单号回写退款流水；否则为支付通知，按 out_trade_no 回写支付流水。
     * 金额沿用通知中的数值口径（与下单时传入模拟网关的金额一致），不另行换算。
     */
    @PostMapping("/alipay/notify")
    public AlipayNotifyRetVo alipayNotify(@RequestBody AlipayNotifyBodyVo notifyBody) {
        if (notifyBody.getOut_biz_no() != null && !notifyBody.getOut_biz_no().isBlank()) {
            // 模拟网关退款成功通知携带 gmt_refund，失败通知无退款时间
            Byte status = notifyBody.getGmt_refund() != null ? RefundTrans.SUCCESS : RefundTrans.FAIL;
            LocalDateTime successTime = notifyBody.getGmt_refund() != null ? notifyBody.getGmt_refund() : notifyBody.getNotify_time();
            Long amount = notifyBody.getRefund_fee() != null ? notifyBody.getRefund_fee().longValue() : null;
            refundService.updateRefundByNotify(notifyBody.getOut_biz_no(), status, notifyBody.getTrade_no(), amount, successTime);
        } else {
            PayNotifyDto payNotifyDto = new PayNotifyDto();
            String tradeStatus = notifyBody.getTrade_status();
            if ("TRADE_SUCCESS".equals(tradeStatus)) {
                payNotifyDto.setStatus(PayTrans.SUCCESS);
            } else if ("TRADE_CLOSED".equals(tradeStatus)) {
                payNotifyDto.setStatus(PayTrans.CANCEL);
            } else {
                payNotifyDto.setStatus(PayTrans.NEW);
            }
            payNotifyDto.setOutTradeNo(notifyBody.getOut_trade_no());
            payNotifyDto.setTransNo(notifyBody.getTrade_no());
            payNotifyDto.setSuccessTime(notifyBody.getGmt_payment() != null ? notifyBody.getGmt_payment() : notifyBody.getNotify_time());
            payNotifyDto.setAmount(notifyBody.getTotal_amount() != null ? notifyBody.getTotal_amount().longValue() : null);

            paymentService.updatePaymentByNotify(payNotifyDto, null);
        }
        return new AlipayNotifyRetVo("success", "成功");
    }
}
