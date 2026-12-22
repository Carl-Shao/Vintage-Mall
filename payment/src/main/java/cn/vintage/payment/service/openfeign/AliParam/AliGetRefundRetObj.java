package cn.vintage.payment.service.openfeign.AliParam;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 查询退款返回值
 * @author Wenbo Li
 * */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AliGetRefundRetObj extends PublicRetObj {
    /*可选*/
    private String trade_no;
    private String out_trade_no; // 订单号
    private String out_request_no; // 退款请求号
    private Double total_amount; // 交易总金额
    private Double refund_amount; // 退款总金额
    private String refund_status = ""; //REFUND_SUCCESS, 为空说明失败
    private LocalDateTime gmt_refund_pay; // 需要在入参的query_options中指定"gmt_refund_pay"值时才返回该字段信息。
    private String refund_hyb_amount;

}
