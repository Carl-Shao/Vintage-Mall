package cn.vintage.order.controller;

import cn.vintage.core.aop.AuditAspect;
import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.aop.RequireAdminAspect;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.order.service.OrderService;
import cn.vintage.order.service.dto.OrderDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderControllerFullHttpTest {
    private final OrderService orders = mock(OrderService.class);
    private final JwtHelper jwt = new JwtHelper();
    private MockMvc mvc;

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
                        withAspects(new OrderController(orders)),
                        withAspects(new AdminOrderController(orders)),
                        withAspects(new InternalOrderController(orders)))
                .setControllerAdvice(new ControllerExceptionHandler()).build();
    }

    private String buyer() { return jwt.createToken(1L, "buyer", 0, 60); }
    private String admin() { return jwt.createToken(9L, "admin", 1, 60); }

    @Test
    void orderLifecycleEndpointsDelegateWithAuthenticatedUser() throws Exception {
        when(orders.list(eq(1L), isNull(), isNull(), eq(1), eq(10))).thenReturn(new PageDto<>(List.of(), 1, 10));
        when(orders.list(isNull(), eq(1L), eq(101), eq(1), eq(10))).thenReturn(new PageDto<>(List.of(), 1, 10));
        when(orders.detail(eq("VM-1"), any())).thenReturn(new OrderDto(1L, "VM-1", 1L, 2L, 9L, "教材", null, 2,
                1, null, null, null, "南门", null, 500L, 0L, 500L, null, 101, null, null, null, null));
        when(orders.pay(eq("VM-1"), any())).thenReturn(new cn.vintage.order.dao.openfeign.dto.PayTransDto(77L));

        mvc.perform(get("/orders/bought").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(get("/orders/sold").header("authorization", buyer()).param("status", "101"))
                .andExpect(status().isOk());
        mvc.perform(get("/orders/VM-1").header("authorization", buyer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderSn").value("VM-1"));
        mvc.perform(post("/orders/VM-1/payment").header("authorization", buyer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(77));
        mvc.perform(put("/orders/VM-1/deliver").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"trackingNo\":\"SF1\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/orders/VM-1/receipt").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(put("/orders/VM-1/cancel").header("authorization", buyer())).andExpect(status().isOk());

        verify(orders).list(1L, null, null, 1, 10);
        verify(orders).list(null, 1L, 101, 1, 10);
        verify(orders).detail(eq("VM-1"), any());
        verify(orders).pay(eq("VM-1"), any());
        verify(orders).deliver(eq("VM-1"), any(), argThat(vo -> "SF1".equals(vo.trackingNo())));
        verify(orders).receive(eq("VM-1"), any());
        verify(orders).cancel(eq("VM-1"), any(), eq(false));
    }

    @Test
    void createOrderDelegatesAndValidatesBody() throws Exception {
        mvc.perform(post("/orders").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(orders);

        when(orders.create(any(), any())).thenReturn(new OrderDto(1L, "VM-1", 1L, 2L, 9L, "教材", null, 2,
                1, null, null, null, "南门", null, 500L, 0L, 500L, null, 101, null, null, null, null));
        mvc.perform(post("/orders").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":9,\"deliveryType\":1,\"place\":\"南门\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderSn").value("VM-1"));
    }

    @Test
    void adminCancelUsesForceFlag() throws Exception {
        mvc.perform(put("/admin/orders/VM-1/cancel").header("authorization", admin()))
                .andExpect(status().isOk());
        verify(orders).cancel(eq("VM-1"), any(), eq(true));
    }

    @Test
    void businessExceptionMappedByAdvice() throws Exception {
        when(orders.detail(eq("VM-404"), any()))
                .thenThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "订单不存在"));
        mvc.perform(get("/orders/VM-404").header("authorization", buyer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errmsg").value("订单不存在"));
    }
}
