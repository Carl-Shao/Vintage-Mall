//School of Informatics Xiamen University, GPL-3.0 license

package cn.vintage.payment.service.channel;

import cn.vintage.core.util.JacksonUtil;
import cn.vintage.payment.dao.bo.*;
import cn.vintage.payment.service.channel.dto.*;
import cn.vintage.payment.service.openfeign.AliPayService;
import cn.vintage.payment.service.openfeign.AliParam.*;

import java.text.Format;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import jakarta.annotation.Resource;
import java.util.ArrayList;


/**
 * 支付宝适配器
 */
@Service("aliPayChannel")
public class AliPayAdaptor implements PayAdaptor {

    private Logger logger = LoggerFactory.getLogger(AliPayAdaptor.class);

    @Resource
    private AliPayService aliPayService;

    private DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");



//    public AliPayAdaptor(AliPayService aliPayService) {
//        this.aliPayService = aliPayService;
//    }

    /**
     * 支付交易
     */

    @Override
    public PostPayTransAdaptorDto createPayment(PayTrans payTrans) {
        PublicRequestParam param = new PublicRequestParam();
        AliPostTransParam p = new AliPostTransParam();
        Channel channel = payTrans.getChannel();
        assert channel != null : "channel不能为空";
        /*set param*/
        p.setOut_trade_no(payTrans.getOutNo());
        p.setSubject("订单");
        p.setTotal_amount(String.valueOf(payTrans.getAmount()));
        /*set public param*/

        param.setPublicParam(channel.getAppid(), "alipay.trade.app.pay",
                channel.getSpMchid(),
                LocalDateTime.now().format(df), JacksonUtil.toJson(p));
        param.setNotify_url(channel.getNotifyUrl());

        AliPostTransRetObj retObj = aliPayService.postTransaction(param).getData();
        PostPayTransAdaptorDto postPayTransAdaptorDto = new PostPayTransAdaptorDto();
        /*set ret*/
        return postPayTransAdaptorDto;
    }

    /**
     * 查询订单信息，用于下单后未收到微信返回信息
     * 更新payTrans中的数据
     */
    @Override
    public GetPayTransAdaptorDto returnOrderByOutNo(PayTrans payTrans) {
        PublicRequestParam param = new PublicRequestParam();
        AliGetTransParam p = new AliGetTransParam();
        Channel channel = payTrans.getChannel();
        assert channel != null : "channel不能为空";
        /*set param*/
        p.setOut_trade_no(payTrans.getOutNo());
        assert p.getOut_trade_no() != null: "out_trade_no不能为空";
        /*set public param*/
        param.setPublicParam(channel.getAppid(), "alipay.trade.query",
                channel.getSpMchid(),
                LocalDateTime.now().format(df), JacksonUtil.toJson(p));

        AliGetTransRetObj retObj = aliPayService.getOrderByOutNo(param).getData();
        GetPayTransAdaptorDto ret = new GetPayTransAdaptorDto();
        /*set ret*/

        return ret;
    }


    /**
     * 买家查询名下订单信息
     */
    @Override
    public GetPayTransAdaptorDto returnOrderByTransId(PayTrans payTrans) {
        PublicRequestParam param = new PublicRequestParam();
        AliGetTransParam p = new AliGetTransParam();
        Channel channel = payTrans.getChannel();
        assert channel != null: "channel不能为空";
        /*set param*/
        p.setTransId(payTrans.getTransNo());
        assert p.getTransId() != null: "transId不能为空";
        /*set public param*/
        param.setPublicParam(channel.getAppid(), "alipay.trade.query",
                channel.getSpMchid(),
                LocalDateTime.now().format(df), JacksonUtil.toJson(p));

        AliGetTransRetObj retObj = aliPayService.getOrderByTransId(param).getData();
        GetPayTransAdaptorDto ret = new GetPayTransAdaptorDto(); // 返回的商品信息
        /*set ret*/
        ret.setAmount((long) (retObj.getTotal_amount() * 100));
        return ret;
    }

    /**
     * 取消订单
     */
    @Override
    public CancelOrderAdaptorDto cancelOrder(PayTrans payTrans) {
        PublicRequestParam param = new PublicRequestParam();
        AliCancelOrderParam p = new AliCancelOrderParam();
        Channel channel = payTrans.getChannel();
        assert channel != null: "channel不能为空";
        /*set param*/
        p.setOut_trade_no(payTrans.getOutNo());
        p.setTrade_no(payTrans.getTransNo());
        assert p.getTrade_no() != null || p.getOut_trade_no() != null:
                "trade_no和out_trade_no不能都为空";
        /*set public param*/
        param.setPublicParam(channel.getAppid(), "alipay.trade.close",
                channel.getSpMchid(),
                LocalDateTime.now().format(df), JacksonUtil.toJson(p));
        
        AliCancelOrderRetObj retObj = aliPayService.cancelOrder(param).getData();
        CancelOrderAdaptorDto ret = new CancelOrderAdaptorDto();
        /*set ret*/
        return ret;
    }

    /**
     * 退款交易
     */
    @Override
    public PostRefundAdaptorDto createRefund(RefundTrans refundTrans) {
        PublicRequestParam param = new PublicRequestParam();
        AliPostRefundParam p = new AliPostRefundParam();
        PayTrans payTrans = refundTrans.getPayTrans();
        assert payTrans != null: "payTrans不能为空";
        Channel channel = payTrans.getChannel();
        assert channel != null: "channel不能为空";
        /*set param*/
        p.setRefund_amount((double) (refundTrans.getAmount() / 100)); // 默认用分存储，但支付宝以元为单位
        p.setTrade_no(payTrans.getTransNo());
        p.setOut_request_no(refundTrans.getOutNo()); // 退款单号
        p.setOut_trade_no(payTrans.getOutNo());
        assert p.getOut_trade_no() != null || p.getTrade_no() != null:
                "out_trade_no和trade_no不能都为空";
        /*set public param*/
        param.setPublicParam(channel.getAppid(), "alipay.trade.refund",
                channel.getSpMchid(),
                LocalDateTime.now().format(df), JacksonUtil.toJson(p));

        AliPostRefundRetObj retObj = aliPayService.postRefundTransaction(param).getData();
        PostRefundAdaptorDto ret = new PostRefundAdaptorDto();
        /*set ret*/
        ret.setStatus(null);
        ret.setAmount((long) (retObj.getRefund_fee() * 100));
        ret.setTransNo(retObj.getTrade_no());
        ret.setSuccessTime(LocalDateTime.now());
        return ret;
    }

    /**
     * 管理员查询退款信息
     */
    @Override
    public GetRefundAdaptorDto returnRefund(RefundTrans refundTrans) {
        PublicRequestParam param = new PublicRequestParam();
        AliGetRefundParam p = new AliGetRefundParam();
        PayTrans payTrans = refundTrans.getPayTrans();
        assert payTrans != null: "payTrans不能为空";
        Channel channel = payTrans.getChannel();
        assert channel != null: "channel不能为空";
        /*set param*/
        if (refundTrans.getTransNo() == null)
            p.setOut_request_no(payTrans.getOutNo());
        else
            p.setOut_request_no(refundTrans.getTransNo());
        p.setOut_trade_no(payTrans.getOutNo());
        p.setTrade_no(payTrans.getTransNo());
        assert p.getTrade_no() != null || p.getOut_trade_no() != null:
                "trade_no和out_trade_no不能都为空";
        /*set public param*/
        param.setPublicParam(channel.getAppid(), "alipay.trade.fastpay.refund.query",
                channel.getSpMchid(),
                LocalDateTime.now().format(df), JacksonUtil.toJson(p));

        AliGetRefundRetObj retObj = aliPayService.getRefund(param).getData();
        GetRefundAdaptorDto ret = new GetRefundAdaptorDto();
        /*set ret*/
        ret.setAmount((long) (retObj.getRefund_amount() * 100));
        return ret;
    }


}
