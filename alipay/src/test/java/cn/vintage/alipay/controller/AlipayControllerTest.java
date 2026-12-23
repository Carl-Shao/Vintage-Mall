package cn.vintage.alipay.controller;

import cn.vintage.alipay.model.vo.PayRetVo;
import cn.vintage.alipay.service.AlipayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AlipayControllerTest {
    private AlipayService service;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        service = mock(AlipayService.class);
        var controller = new AlipayController();
        ReflectionTestUtils.setField(controller, "alipayService", service);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void appAndWapPayBothDispatchToPay() throws Exception {
        var ret = new PayRetVo();
        ret.setOutTradeNo("OT1");
        ret.setTradeNo("ALI1");
        when(service.pay(anyString())).thenReturn(ret);

        // payment 的 AliPayAdaptor 调用 app.pay，适配器与 wap.pay 共用下单逻辑
        mvc.perform(post("/internal/alipay/gateway.do")
                        .param("method", "alipay.trade.app.pay")
                        .param("biz_content", "{\"out_trade_no\":\"OT1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.out_trade_no").value("OT1"))
                .andExpect(jsonPath("$.data.trade_no").value("ALI1"));

        mvc.perform(post("/internal/alipay/gateway.do")
                        .param("method", "alipay.trade.wap.pay")
                        .param("biz_content", "{\"out_trade_no\":\"OT1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.out_trade_no").value("OT1"));

        verify(service, times(2)).pay(anyString());
    }

    @Test
    void unknownMethodReturnsEmptyDataWithoutDownstreamCalls() throws Exception {
        mvc.perform(post("/internal/alipay/gateway.do")
                        .param("method", "alipay.trade.unknown")
                        .param("biz_content", "{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errno").value(0));
        verifyNoInteractions(service);
    }
}
