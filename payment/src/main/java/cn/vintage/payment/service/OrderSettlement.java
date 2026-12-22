package cn.vintage.payment.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.util.JacksonUtil;
import cn.vintage.payment.service.openfeign.*;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderSettlement {
    private final JdbcTemplate db;
    private final AliPayService alipay;
    private final OrderClient orders;
    @Value("${payment.order.channel-id:1}") private long channelId;

    private record Payment(long id, long buyer, long amount, int status, LocalDateTime deadline) {}

    private Payment payment(String sn) {
        return db.queryForObject("select id,buyer_id,amount,status,time_expire from payment_pay_trans where out_no=?",
                (r,n) -> new Payment(r.getLong(1), r.getLong(2), r.getLong(3), r.getInt(4),
                        r.getTimestamp(5).toLocalDateTime()), sn);
    }

    @Transactional
    public long start(String sn, long buyer, long amount, LocalDateTime deadline) {
        db.update("""
                insert into payment_pay_trans(out_no,buyer_id,amount,channel_id,time_begin,time_expire,order_sync_at)
                select ?,?,?,id,now(),?,now() from payment_channel where id=? and status=0
                on duplicate key update out_no=payment_pay_trans.out_no
                """, sn, buyer, amount, deadline, channelId);
        Payment p = payment(sn);
        if (p.buyer != buyer || p.amount != amount) throw new BusinessException(ReturnNo.FIELD_NOTVALID);
        return p.id;
    }

    private JsonNode gateway(String method, Map<String,Object> params) {
        var response = alipay.orderGateway(method, JacksonUtil.toJson(params));
        if (response == null || response.getData() == null) throw new IllegalStateException("支付宝未返回业务结果");
        return response.getData();
    }

    @Scheduled(fixedDelayString="${payment.order.poll-ms:1000}")
    public void reconcile() {
        for (String sn : db.queryForList("select out_no from payment_pay_trans where order_sync_at<=now() order by order_sync_at limit 100", String.class)) {
            if (db.update("update payment_pay_trans set order_sync_at=date_add(now(),interval 15 second) where out_no=? and order_sync_at<=now()", sn) == 0) continue;
            try { sync(sn); } catch (RuntimeException e) { log.warn("订单支付 {} 等待重试", sn, e); }
        }
    }

    private void sync(String sn) {
        Payment p = payment(sn);
        if (p.status != 1) {
            var query = gateway("alipay.trade.query", Map.of("out_trade_no", sn));
            boolean expired = !p.deadline.isAfter(LocalDateTime.now());
            if ("ACQ.TRADE_NOT_EXIST".equals(query.path("sub_code").asText())) {
                if (expired) { closeLocal(sn); return; }
                gateway("alipay.trade.app.pay", Map.of("out_trade_no", sn, "total_amount", p.amount));
                return;
            }
            String state = query.path("trade_status").asText();
            if ("TRADE_CLOSED".equals(state)) { closeLocal(sn); return; }
            if ("WAIT_BUYER_PAY".equals(state) && expired) gateway("alipay.trade.close", Map.of("out_trade_no", sn));
            if (!"TRADE_SUCCESS".equals(state) && !"TRADE_FINISHED".equals(state)) return;
            if (!sn.equals(query.path("out_trade_no").asText()) || query.path("total_amount").asLong(-1) != p.amount)
                throw new IllegalStateException("渠道订单或金额不匹配");
            db.update("update payment_pay_trans set status=1,success_time=now() where out_no=? and status=0", sn);
        }
        var result = orders.paid(sn, p.id, p.amount);
        if (result != null && Integer.valueOf(0).equals(result.getErrno()))
            db.update("update payment_pay_trans set order_sync_at=null where out_no=?", sn);
    }

    private void closeLocal(String sn) {
        db.update("update payment_pay_trans set status=5,order_sync_at=null where out_no=? and status=0", sn);
    }

    @Transactional
    public void refund(String sn, long amount) {
        Payment p = payment(sn);
        if (amount <= 0 || amount != p.amount || p.status != 1) throw new BusinessException(ReturnNo.STATENOTALLOW);
        String key = "R-" + sn;
        db.update("""
                insert into payment_refund_trans(pay_trans_id,out_no,amount) values(?,?,?)
                on duplicate key update out_no=payment_refund_trans.out_no
                """, p.id, key, amount);
        Map<String,Object> ids = Map.of("out_trade_no", sn, "out_request_no", key);
        var query = gateway("alipay.trade.fastpay.refund.query", ids);
        if ("ACQ.TRADE_NOT_EXIST".equals(query.path("sub_code").asText())) {
            gateway("alipay.trade.refund", Map.of("out_trade_no", sn, "out_request_no", key, "refund_amount", amount));
            query = gateway("alipay.trade.fastpay.refund.query", ids);
        }
        if (!"REFUND_SUCCESS".equals(query.path("refund_status").asText()) || query.path("refund_amount").asLong(-1) != amount)
            throw new BusinessException(ReturnNo.STATENOTALLOW, "退款尚未成功");
        db.update("update payment_refund_trans set status=1,success_time=coalesce(success_time,now()) where out_no=?", key);
    }
}
