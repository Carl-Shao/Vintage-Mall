package cn.vintage.region.controller;

import cn.vintage.core.aop.AuditAspect;
import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.aop.RequireAdminAspect;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.region.service.RegionService;
import cn.vintage.region.service.dto.IdNameDto;
import cn.vintage.region.service.dto.RegionDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RegionControllerFullHttpTest {
    private final RegionService regions = mock(RegionService.class);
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
                        withAspects(new AdminRegionController(regions)),
                        withAspects(new UnAuthorizedController(regions)),
                        withAspects(new InternalRegionController(regions)))
                .setControllerAdvice(new ControllerExceptionHandler(), new BusinessExceptionAdvice()).build();
    }

    private String admin() { return jwt.createToken(1L, "admin", 1, 60); }

    @Test
    void adminSubRegionsAndCreate() throws Exception {
        when(regions.retrieveSubRegionsById(0L, 1, 10, true)).thenReturn(new PageDto<>(List.of(), 1, 10));
        mvc.perform(get("/admin/regions/0/subregions").header("authorization", admin()))
                .andExpect(status().isOk());
        verify(regions).retrieveSubRegionsById(0L, 1, 10, true);

        when(regions.createSubRegions(eq(0L), eq("新区"), eq("区"), eq("全称"), eq("py"),
                eq(1.0), eq(2.0), eq("350000"), eq("361000"), eq("0592"), any()))
                .thenReturn(new IdNameDto(9L, "新区"));
        mvc.perform(post("/admin/regions/0/subregions").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"name":"新区","shortName":"区","mergerName":"全称","pinyin":"py",
                                 "lng":"1.0","lat":"2.0","areaCode":"350000","zipCode":"361000","cityCode":"0592"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("新区"));
    }

    @Test
    void adminCreateValidatesAndParsesNumbers() throws Exception {
        mvc.perform(post("/admin/regions/0/subregions").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errno").value(ReturnNo.FIELD_NOTVALID.getErrNo()));
        verifyNoInteractions(regions);

        mvc.perform(post("/admin/regions/0/subregions").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"name":"新区","shortName":"区","mergerName":"全称","pinyin":"py",
                                 "lng":"abc","lat":"2.0","areaCode":"350000","zipCode":"361000","cityCode":"0592"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errno").value(ReturnNo.FIELD_NOTVALID.getErrNo()));
    }

    @Test
    void adminUpdateRejectsBlankFieldsAndParsesNumbers() throws Exception {
        mvc.perform(put("/admin/regions/4").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errno").value(ReturnNo.FIELD_NOTVALID.getErrNo()));
        verify(regions, never()).updateRegionById(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());

        mvc.perform(put("/admin/regions/4").header("authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"新名\"}"))
                .andExpect(status().isOk());
        verify(regions).updateRegionById(eq(4L), eq("新名"), isNull(), isNull(), isNull(),
                isNull(), isNull(), isNull(), isNull(), isNull(), any());
    }

    @Test
    void adminSuspendResumeAndDeleteDelegate() throws Exception {
        mvc.perform(put("/admin/regions/4/suspend").header("authorization", admin())).andExpect(status().isOk());
        mvc.perform(put("/admin/regions/4/resume").header("authorization", admin())).andExpect(status().isOk());
        mvc.perform(delete("/admin/regions/4").header("authorization", admin())).andExpect(status().isOk());
        verify(regions).updateRegionStatusById(eq(4L), eq(cn.vintage.region.dao.bo.Region.SUSPENDED),
                isNull(), any());
        verify(regions).updateRegionStatusById(eq(4L), eq(cn.vintage.region.dao.bo.Region.ABANDONED),
                isNull(), any());
        verify(regions).updateRegionStatusById(eq(4L), eq(cn.vintage.region.dao.bo.Region.VALID),
                isNull(), any());
    }

    @Test
    void publicEndpointsDelegate() throws Exception {
        when(regions.retrieveRegionsStates()).thenReturn(List.of());
        when(regions.retrieveSubRegionsById(0L, 1, 10, false)).thenReturn(new PageDto<>(List.of(), 1, 10));
        var dto = new RegionDto();
        dto.setId(3L);
        dto.setName("校区");
        when(regions.findRegionById(3L)).thenReturn(dto);

        mvc.perform(get("/regions/states")).andExpect(status().isOk());
        mvc.perform(get("/regions/0/subregions")).andExpect(status().isOk());
        mvc.perform(get("/regions/3")).andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("校区"));
        mvc.perform(get("/internal/regions/3/parents")).andExpect(status().isOk());

        verify(regions).retrieveSubRegionsById(0L, 1, 10, false);
        verify(regions).findRegionById(3L);
        verify(regions).retrieveParentsRegionsById(3L);
    }
}
