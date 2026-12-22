//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.service.channel.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 请求退款
 * */
@Data
@NoArgsConstructor
public class PostRefundAdaptorDto {

    /**
     * 支付的用户id
     * alipay： buyer_user_id
     */

    /**
     * 退款的交易单号
     * alipay: trade_no
     */
    protected String transNo;

    /**
     * 退款金额
     * alipay: refund_fee
     */
    protected Long amount;

    /**
     * 交易时间
     * alipay: =now
     */
    protected LocalDateTime successTime;

    /**
     * 状态
     * alipay: null
     */
    private Byte status;
}
