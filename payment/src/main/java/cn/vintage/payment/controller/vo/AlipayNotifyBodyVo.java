package cn.vintage.payment.controller.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 模拟支付宝异步通知体，与 alipay 模块的 NotifyBody JSON 字段一一对应。
 * 支付通知与退款通知共用该结构：out_biz_no 不为空时为退款通知。
 */
@Data
@NoArgsConstructor
public class AlipayNotifyBodyVo {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime notify_time;

    private String out_trade_no;

    private BigDecimal total_amount;

    private String trade_status;

    /** 退款通知时返回退款申请流水号，支付通知时为空 */
    private String out_biz_no;

    private BigDecimal buyer_pay_amount;

    private BigDecimal refund_fee;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime gmt_refund;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime gmt_payment;

    private String trade_no;
}
