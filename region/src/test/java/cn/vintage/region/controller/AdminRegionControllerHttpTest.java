package cn.vintage.region.controller;

import cn.vintage.core.aop.AuditAspect;
import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.aop.RequireAdminAspect;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.util.JwtHelper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import cn.vintage.region.dao.bo.Region;
import cn.vintage.region.service.RegionService;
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

class AdminRegionControllerHttpTest {
    private final RegionService regions = mock(RegionService.class);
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
                        withAspects(new AdminRegionController(regions)),
                        withAspects(new UnAuthorizedController(regions)),
                        withAspects(new InternalRegionController(regions)))
                .setControllerAdvice(new ControllerExceptionHandler(), new BusinessExceptionAdvice()).build();
    }

    // region 模块没有 BusinessException 处理器，靠 core 的 ControllerAspect 兜底；
    // standalone 代理下复刻其状态码映射，避免异常直穿
    @RestControllerAdvice
    static class BusinessExceptionAdvice {
        @ExceptionHandler(BusinessException.class)
        ResponseEntity<ReturnObject> handle(BusinessException e) {
            return ResponseEntity.status(ControllerAspect.httpStatus(e.getErrno()))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .body(new ReturnObject(e.getErrno(), e.getMessage()));
        }
    }

    private String token(int userLevel) {
        return jwt.createToken(1L, "admin", userLevel, 60);
    }

    @Test
    void adminWritesRequireAdministratorToken() throws Exception {
        mvc.perform(delete("/admin/regions/4")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/admin/regions/4").header("authorization", token(0)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(regions);

        mvc.perform(delete("/admin/regions/4").header("authorization", token(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errno").value(0));
        verify(regions).updateRegionStatusById(eq(4L), eq(Region.ABANDONED), isNull(),
                argThat(u -> u.getUserLevel() == 1));
    }

    @Test
    void publicSubRegionsDelegateWithNonAdminView() throws Exception {
        when(regions.retrieveSubRegionsById(0L, 1, 10, false))
                .thenReturn(new PageDto<>(List.of(), 1, 10));
        mvc.perform(get("/regions/0/subregions")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errno").value(0));
        verify(regions).retrieveSubRegionsById(0L, 1, 10, false);
    }
}
