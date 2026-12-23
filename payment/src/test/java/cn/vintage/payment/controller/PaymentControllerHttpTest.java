package cn.vintage.payment.controller;

import cn.vintage.core.aop.AuditAspect;
import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.aop.RequireAdminAspect;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.payment.dao.bo.Channel;
import cn.vintage.payment.dao.bo.PayTrans;
import cn.vintage.payment.dao.bo.RefundTrans;
import cn.vintage.payment.service.ChannelService;
import cn.vintage.payment.service.PaymentService;
import cn.vintage.payment.service.RefundService;
import cn.vintage.payment.service.dto.PayNotifyDto;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PaymentControllerHttpTest {
    private final ChannelService channels = mock(ChannelService.class);
    private final PaymentService payments = mock(PaymentService.class);
    private final RefundService refunds = mock(RefundService.class);
    private final JwtHelper jwt = new JwtHelper();
    private MockMvc mvc;

    // payment 模块与 region 相同，靠 core 的 ControllerAspect 兜底 BusinessException；
    // standalone 代理下复刻其状态码映射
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
                        withAspects(new InternalPaymentController(payments, refunds)))
                .setControllerAdvice(new ControllerExceptionHandler(), new BusinessExceptionAdvice()).build();
    }

    private String token(int userLevel) {
        return jwt.createToken(1L, "admin", userLevel, 60);
    }

    @Test
    void adminChannelWritesRequireAdministratorToken() throws Exception {
        mvc.perform(put("/channels/1/valid")).andExpect(status().isUnauthorized());
        mvc.perform(put("/channels/1/valid").header("authorization", token(0)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(channels);

        when(channels.updateChannelStatus(eq(1L), eq(Channel.VALID), any()))
                .thenReturn(new ReturnObject(cn.vintage.core.model.ReturnNo.OK));
        mvc.perform(put("/channels/1/valid").header("authorization", token(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errno").value(0));
        verify(channels).updateChannelStatus(eq(1L), eq(Channel.VALID),
                argThat(u -> u.getUserLevel() == 1));
    }

    @Test
    void alipayNotifyRoutesPaymentAndRefundNotifications() throws Exception {
        when(payments.updatePaymentByNotify(any(), isNull()))
                .thenReturn(new ReturnObject(cn.vintage.core.model.ReturnNo.OK));

        mvc.perform(post("/alipay/notify").contentType(MediaType.APPLICATION_JSON).content("""
                        {"notify_time":"2026-12-22 10:00:00","out_trade_no":"OT1","total_amount":10000.00,
                         "trade_status":"TRADE_SUCCESS","gmt_payment":"2026-12-22 09:59:00","trade_no":"ALI1"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("success"));

        var captor = ArgumentCaptor.forClass(PayNotifyDto.class);
        verify(payments).updatePaymentByNotify(captor.capture(), isNull());
        assertEquals("OT1", captor.getValue().getOutTradeNo());
        assertEquals(PayTrans.SUCCESS, captor.getValue().getStatus());
        verifyNoInteractions(refunds);

        mvc.perform(post("/alipay/notify").contentType(MediaType.APPLICATION_JSON).content("""
                        {"notify_time":"2026-12-22 11:00:00","out_trade_no":"OT1","total_amount":10000.00,
                         "trade_status":"TRADE_SUCCESS","out_biz_no":"RF1","refund_fee":50.00,
                         "gmt_refund":"2026-12-22 11:01:00","gmt_payment":"2026-12-22 09:59:00","trade_no":"ALI9"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("success"));

        verify(refunds).updateRefundByNotify(eq("RF1"), eq(RefundTrans.SUCCESS), eq("ALI9"), eq(50L), any());
        verify(payments, times(1)).updatePaymentByNotify(any(), isNull());
    }
}
