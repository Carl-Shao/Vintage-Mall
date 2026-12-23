package cn.vintage.order.controller;

import cn.vintage.core.aop.AuditAspect;
import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.aop.RequireAdminAspect;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.order.service.OrderService;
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

class OrderControllerHttpTest {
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

    private String token(int userLevel) {
        return jwt.createToken(1L, "user", userLevel, 60);
    }

    @Test
    void creatingOrderRequiresLogin() throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":9,\"deliveryType\":1,\"place\":\"南门\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(orders);
    }

    @Test
    void adminOrderListRequiresAdministrator() throws Exception {
        mvc.perform(get("/admin/orders").header("authorization", token(0)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(orders);

        when(orders.list(isNull(), isNull(), isNull(), eq(1), eq(10)))
                .thenReturn(new PageDto<>(List.of(), 1, 10));
        mvc.perform(get("/admin/orders").header("authorization", token(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errno").value(0));
        verify(orders).list(isNull(), isNull(), isNull(), eq(1), eq(10));
    }

    @Test
    void internalPaidCallbackDelegatesWithoutLogin() throws Exception {
        mvc.perform(post("/internal/orders/VM-1/paid")
                        .param("paymentId", "10").param("amount", "500"))
                .andExpect(status().isOk());
        verify(orders).paid("VM-1", 10L, 500L);
    }
}
