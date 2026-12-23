package cn.vintage.alipay.controller;

import cn.vintage.alipay.model.vo.*;
import cn.vintage.alipay.service.AlipayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AlipayControllerDispatchTest {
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
    void allGatewayMethodsDispatchToServiceAndWrapInInternalReturnObject() throws Exception {
        when(service.pay("{}")).thenReturn(new PayRetVo());
        when(service.payQuery("{}")).thenReturn(new PayQueryRetVo());
        when(service.close("{}")).thenReturn(new CloseRetVo());
        when(service.refund("{}")).thenReturn(new RefundRetVo());
        when(service.refundQuery("{}")).thenReturn(new RefundQueryRetVo());
        when(service.downloadUrlQuery()).thenReturn(new DownloadUrlQueryRetVo("https://u"));
        when(service.royaltyRelationBind(eq("app"), eq("{}"))).thenReturn(new RoyaltyRelationRetVo());
        when(service.royaltyRelationUnBind(eq("app"), eq("{}"))).thenReturn(new RoyaltyRelationUnBindRetVo());
        when(service.royaltyRelationQuery(eq("app"), eq("{}"))).thenReturn(new RoyaltyRelationQueryRetVo());
        when(service.settleOrder(eq("app"), eq("{}"))).thenReturn(new RoyaltyRelationSettleRetVo("T1", "S1"));
        when(service.querySettle("{}")).thenReturn(new RoyaltySettleQueryRetVo("S1", "t", java.util.List.of()));

        for (String method : new String[]{
                "alipay.trade.wap.pay", "alipay.trade.app.pay", "alipay.trade.query", "alipay.trade.close",
                "alipay.trade.refund", "alipay.trade.fastpay.refund.query", "alipay.trade.refund.query",
                "alipay.data.dataservice.bill.downloadurl.query", "alipay.trade.royalty.relation.bind",
                "alipay.trade.royalty.relation.unbind", "alipay.trade.royalty.relation.batchquery",
                "alipay.trade.order.settle", "alipay.trade.order.settle.query"}) {
            mvc.perform(post("/internal/alipay/gateway.do")
                            .param("app_id", "app").param("method", method).param("biz_content", "{}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.errno").value(0));
        }

        verify(service, times(2)).pay("{}");
        verify(service).payQuery("{}");
        verify(service).close("{}");
        verify(service).refund("{}");
        verify(service, times(2)).refundQuery("{}");
        verify(service).downloadUrlQuery();
        verify(service).royaltyRelationBind("app", "{}");
        verify(service).royaltyRelationUnBind("app", "{}");
        verify(service).royaltyRelationQuery("app", "{}");
        verify(service).settleOrder("app", "{}");
        verify(service).querySettle("{}");
    }

    @Test
    void missingRequiredParamsAreBadRequest() throws Exception {
        mvc.perform(post("/internal/alipay/gateway.do").param("method", "alipay.trade.query"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/internal/alipay/gateway.do").param("biz_content", "{}"))
                .andExpect(status().isBadRequest());
    }
}
