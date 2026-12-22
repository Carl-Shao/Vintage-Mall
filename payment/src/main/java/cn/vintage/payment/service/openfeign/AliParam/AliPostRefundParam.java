package cn.vintage.payment.service.openfeign.AliParam;

import lombok.*;


/**
 * 发起退款参数
 * @author Wenbo Li
 * */
@Data
@NoArgsConstructor
public class AliPostRefundParam {
    /*必选*/
    /**
     * 退款金额
     * */
    @NonNull
    private Double refund_amount;

    /*二选一*/
    /**
     * 支付交易号
     * refundTrans.payTrans.trans_no
     * */
    private String trade_no;
    /**
     * 卖家订单号
     * refundTrans.payTrans.out_no
     * */
    private String out_trade_no;

    /*可选*/
    /**
     * 卖家订单号
     * refundTrans.out_no
     * */
    private String out_request_no;

    private String refund_reason;

    private String[] query_options; // refund_detail_item_list：退款使用的资金渠道；deposit_back_info：触发银行卡冲退信息通知

}
