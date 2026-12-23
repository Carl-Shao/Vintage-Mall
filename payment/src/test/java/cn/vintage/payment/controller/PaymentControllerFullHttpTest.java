package cn.vintage.payment.controller;

import cn.vintage.core.aop.AuditAspect;
import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.aop.RequireAdminAspect;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.service.ChannelService;
import cn.vintage.payment.service.OrderSettlement;
import cn.vintage.payment.service.PaymentService;
import cn.vintage.payment.service.RefundService;
import cn.vintage.payment.service.dto.RefundTransDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PaymentControllerFullHttpTest {
    private final ChannelService channels = mock(ChannelService.class);
    private final PaymentService payments = mock(PaymentService.class);
    private final RefundService refunds = mock(RefundService.class);
    private final OrderSettlement settlement = mock(OrderSettlement.class);
    private final JwtHelper jwt = new JwtHelper();
    private MockMvc mvc;

    @RestControllerAdvice
    static class BusinessExceptionAdvice {
        @ExceptionHandler(BusinessException.class)
        ResponseEntity<ReturnObject> handle(BusinessException e) {
            return ResponseEntity.status(ControllerAspect.httpStatus(e.getErrno()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ReturnObject(e.getErrno(), e.getMessage()));
        }
    }

    private Object withAspects(Object controller) {
        var responses = new ControllerAspect();
        ReflectionTestUtils.setField(responses, "default_page_size", 10);
        ReflectionTestUtils.setField(responses, "max_page_size", 100);
        var proxy = new AspectJProxyFactory(controller);
        proxy.addAspect(new AuditAspect());
        proxy.addAspect(new RequireAdminAspect());
        proxy.addAspect(responses);
        return proxy.getProxy();
    }

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(
                        withAspects(new AdminPaymentController(payments, refunds, channels)),
                        withAspects(new CustomerController(channels, payments, refunds)),
                        withAspects(new InternalPaymentController(payments, refunds)),
                        new OrderSettlementController(settlement))
                .setControllerAdvice(new ControllerExceptionHandler(), new BusinessExceptionAdvice()).build();
    }

    private String admin() {
        return jwt.createToken(1L, "admin", 1, 60);
    }

    private String buyer() {
        return jwt.createToken(7L, "buyer", 0, 60);
    }

    @Test
    void adminChannelInvalidAndQueries() throws Exception {
        when(channels.updateChannelStatus(eq(2L), eq(Channel.INVALID), any()))
                .thenReturn(new ReturnObject(ReturnNo.OK));
        when(refunds.findRefundById(5L)).thenReturn(new RefundTransDto());
        when(payments.retrieveRefunds(9L, 1, 10)).thenReturn(new PageDto<>(List.of(), 1, 10));
        when(payments.retrievePayments(eq(2L), eq("T1"), any(), any(), eq(1), eq(10)))
                .thenReturn(new PageDto<>(List.of(), 1, 10));

        mvc.perform(put("/channels/2/invalid").header("authorization", admin())).andExpect(status().isOk());
        mvc.perform(get("/refunds/5").header("authorization", admin())).andExpect(status().isOk());
        mvc.perform(get("/payments/9/refunds").header("authorization", admin()).param("page", "1").param("pageSize", "10"))
                .andExpect(status().isOk());
        mvc.perform(get("/channels/2/payments").header("authorization", admin()).param("transNo", "T1"))
                .andExpect(status().isOk());

        verify(channels).updateChannelStatus(eq(2L), eq(Channel.INVALID), any());
        verify(refunds).findRefundById(5L);
        verify(payments).retrieveRefunds(9L, 1, 10);
        verify(payments).retrievePayments(eq(2L), eq("T1"),
                eq(cn.vintage.core.model.Constants.BEGIN_TIME), eq(cn.vintage.core.model.Constants.END_TIME), eq(1), eq(10));
    }

    @Test
    void adminQueriesRequireAdminToken() throws Exception {
        mvc.perform(get("/refunds/5")).andExpect(status().isUnauthorized());
        mvc.perform(get("/refunds/5").header("authorization", buyer())).andExpect(status().isForbidden());
        verifyNoInteractions(refunds);
    }

    @Test
    void customerStatesAndChannels() throws Exception {
        when(channels.retrieveValidChannel(1, 10)).thenReturn(new PageDto<>(List.of(), 1, 10));
        when(payments.retrievePaymentStates()).thenReturn(new ReturnObject(List.of()));

        mvc.perform(get("/refund/states")).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(6));
        mvc.perform(get("/channels")).andExpect(status().isOk()).andExpect(jsonPath("$.errno").value(0));
        mvc.perform(get("/payments/states")).andExpect(status().isOk());
        verify(channels).retrieveValidChannel(1, 10);
    }

    @Test
    void customerLegacyAlipayNotifyMapsAllStatuses() throws Exception {
        when(payments.updatePaymentByNotify(any(), any())).thenReturn(new ReturnObject(ReturnNo.OK));
        String json = """
                {"out_trade_no":"OT1","trade_no":"ALI1","trade_status":"%s",
                 "gmt_payment":"2026-12-22 10:00:00","recipet_amount":100}
                """;
        mvc.perform(post("/notify/payments/alipay").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content(json.formatted("TRADE_SUCCESS")))
                .andExpect(status().isOk());
        mvc.perform(post("/notify/payments/alipay").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content(json.formatted("TRADE_CLOSED")))
                .andExpect(status().isOk());
        mvc.perform(post("/notify/payments/alipay").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content(json.formatted("WAIT_BUYER_PAY")))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(cn.vintage.payment.service.dto.PayNotifyDto.class);
        verify(payments, times(3)).updatePaymentByNotify(captor.capture(), any());
        assertEquals(List.of(PayTrans.SUCCESS, PayTrans.CANCEL, PayTrans.NEW),
                captor.getAllValues().stream().map(dto -> dto.getStatus()).toList());
        assertEquals("OT1", captor.getValue().getOutTradeNo());
        assertEquals("ALI1", captor.getValue().getTransNo());
        assertEquals(Long.valueOf(100L), captor.getValue().getAmount());
    }

    @Test
    void gatewayNotifyHandlesClosedAndPendingPaymentStatuses() throws Exception {
        when(payments.updatePaymentByNotify(any(), isNull())).thenReturn(new ReturnObject(ReturnNo.OK));
        for (String status : List.of("TRADE_CLOSED", "WAIT")) {
            mvc.perform(post("/alipay/notify").contentType(MediaType.APPLICATION_JSON).content("""
                            {"notify_time":"2026-12-22 10:00:00","out_trade_no":"OT2","total_amount":200.00,
                             "trade_status":"%s"}
                            """.formatted(status)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("success"));
        }
        var captor = ArgumentCaptor.forClass(cn.vintage.payment.service.dto.PayNotifyDto.class);
        verify(payments, times(2)).updatePaymentByNotify(captor.capture(), isNull());
        assertEquals(PayTrans.CANCEL, captor.getAllValues().get(0).getStatus());
        assertEquals(PayTrans.NEW, captor.getAllValues().get(1).getStatus());
    }

    @Test
    void gatewayNotifyAcceptsMissingTotalAmount() throws Exception {
        when(payments.updatePaymentByNotify(any(), isNull())).thenReturn(new ReturnObject(ReturnNo.OK));
        mvc.perform(post("/alipay/notify").contentType(MediaType.APPLICATION_JSON).content("""
                        {"notify_time":"2026-12-22 10:00:00","out_trade_no":"OT2",
                         "trade_status":"TRADE_SUCCESS"}
                        """))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(cn.vintage.payment.service.dto.PayNotifyDto.class);
        verify(payments).updatePaymentByNotify(captor.capture(), isNull());
        assertNull(captor.getValue().getAmount());
    }

    @Test
    void gatewayNotifyHandlesFailedRefundWithoutGmtRefund() throws Exception {
        mvc.perform(post("/alipay/notify").contentType(MediaType.APPLICATION_JSON).content("""
                        {"notify_time":"2026-12-22 11:00:00","out_trade_no":"OT1","out_biz_no":"RF1",
                         "trade_status":"TRADE_SUCCESS","trade_no":"ALI9"}
                        """))
                .andExpect(status().isOk());
        verify(refunds).updateRefundByNotify(eq("RF1"), eq(cn.vintage.payment.dao.bo.RefundTrans.FAIL),
                eq("ALI9"), isNull(), any());
        verifyNoInteractions(payments);
    }

    @Test
    void internalPaymentEndpointsUseLoginUserAndDelegate() throws Exception {
        when(payments.findPayment(3L)).thenReturn(new cn.vintage.payment.service.dto.FullPayTransDto());
        when(refunds.findRefundById(4L)).thenReturn(new RefundTransDto());
        when(payments.createPayment(any(), any(), eq(1L), eq(100L), any()))
                .thenReturn(new cn.vintage.payment.service.dto.PayTransDto());
        when(refunds.createRefund(eq(5L), eq(10L), any())).thenReturn(new RefundTransDto());

        mvc.perform(post("/internal/payments").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"timeBegin":"2026-12-22T10:00:00","timeEnd":"2026-12-22T11:00:00",
                                 "channelId":1,"amount":100}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/internal/payments/5/refunds").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/internal/refunds/4").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(delete("/internal/refunds/4").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(get("/internal/payments/3").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(delete("/internal/payments/3").header("authorization", buyer())).andExpect(status().isOk());

        verify(payments).cancelPayment(eq(3L), any());
        verify(refunds).cancelRefundById(eq(4L), any());
        verify(payments).createPayment(any(), any(), eq(1L), eq(100L), argThat(u -> u.getId() == 7L));
    }

    @Test
    void internalCreatePaymentRejectsEndBeforeBegin() throws Exception {
        mvc.perform(post("/internal/payments").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"timeBegin":"2026-12-22T11:00:00","timeEnd":"2026-12-22T10:00:00",
                                 "channelId":1,"amount":100}
                                """))
                .andExpect(status().isBadRequest());
        verify(payments, never()).createPayment(any(), any(), any(), any(), any());
    }

    @Test
    void internalCreatePaymentValidatesBody() throws Exception {
        mvc.perform(post("/internal/payments").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errno").value(3));
    }

    @Test
    void orderSettlementControllerDelegates() throws Exception {
        when(settlement.start(eq("VM-abc123"), eq(7L), eq(100L), any())).thenReturn(42L);

        mvc.perform(post("/internal/orders/VM-abc123/payment").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerId\":7,\"amount\":100,\"timeEnd\":\"2026-12-22T11:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(42));

        mvc.perform(post("/internal/orders/VM-abc123/refund").param("amount", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errno").value(0));

        verify(settlement).refund("VM-abc123", 100L);

        mvc.perform(post("/internal/orders/VM-abc123/payment").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerId\":0,\"amount\":-1}"))
                .andExpect(status().isBadRequest());
    }
}
