package cn.vintage.user.controller;

import cn.vintage.core.aop.AuditAspect;
import cn.vintage.core.aop.ControllerAspect;
import cn.vintage.core.aop.RequireAdminAspect;
import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.user.service.AddressService;
import cn.vintage.user.service.MessageService;
import cn.vintage.user.service.UserService;
import cn.vintage.user.service.dto.SimpleUserDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserControllerTest {
    private final UserService users = mock(UserService.class);
    private final AddressService addresses = mock(AddressService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(
                        withAspects(new UserController(users, addresses, mock(MessageService.class))),
                        withAspects(new UnAuthorizedController(users)),
                        withAspects(new AdminUserController(users)),
                        new InternalUserController(users, addresses))
                .setControllerAdvice(new ControllerExceptionHandler()).build();
    }

    private Object withAspects(Object controller) {
        ControllerAspect responses = new ControllerAspect();
        ReflectionTestUtils.setField(responses, "default_page_size", 10);
        ReflectionTestUtils.setField(responses, "max_page_size", 100);
        AspectJProxyFactory proxy = new AspectJProxyFactory(controller);
        proxy.addAspect(new AuditAspect());
        proxy.addAspect(new RequireAdminAspect());
        proxy.addAspect(responses);
        return proxy.getProxy();
    }

    private String token(int userLevel) {
        return new JwtHelper().createToken(12L, "buyer", userLevel, 60);
    }

    @Test
    void publicRegistrationValidatesTheBodyAndSetsCreated() throws Exception {
        mvc.perform(post("/users/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errno").value(3));
        verifyNoInteractions(users);
        mvc.perform(post("/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"u","password":"test","nickname":"n","mobile":"123","campusId":"s"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void selfUsesTheAuthenticatedUserId() throws Exception {
        mvc.perform(get("/users/self")).andExpect(status().isUnauthorized());
        mvc.perform(get("/users/self").header("authorization", token(0)))
                .andExpect(status().isOk());
        verify(users).profile(12L);
    }

    @Test
    void onlyPlatformCanReachTheAdminService() throws Exception {
        mvc.perform(put("/admin/users/8/ban").header("authorization", token(0)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(users);
        mvc.perform(get("/admin/users").header("authorization", token(1))
                        .param("page", "2").param("pageSize", "5").param("status", "1").param("keyword", "nick"))
                .andExpect(status().isOk());
        verify(users).list(2, 5, 1, "nick");
    }

    @Test
    void publicAndInternalResponsesExposeOnlyThePublicProfile() throws Exception {
        when(users.publicProfile(8L)).thenReturn(new SimpleUserDto(8L, "seller", "a.png", 100));
        for (String path : new String[]{"/users/8", "/internal/users/8"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.data.nickname").value("seller"))
                    .andExpect(jsonPath("$.data.mobile").doesNotExist());
        }
        when(addresses.findOwned(8L, 3L)).thenThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "地址不存在"));
        mvc.perform(get("/internal/users/8/addresses/3")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errmsg").value("地址不存在"));
    }
}
