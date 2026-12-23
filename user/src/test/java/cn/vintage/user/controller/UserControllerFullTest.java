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
import cn.vintage.user.service.dto.AddressDto;
import cn.vintage.user.service.dto.LoginRetDto;
import cn.vintage.user.service.dto.MessageDto;
import cn.vintage.user.service.dto.UserInfoDto;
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

class UserControllerFullTest {
    private final UserService users = mock(UserService.class);
    private final AddressService addresses = mock(AddressService.class);
    private final MessageService messages = mock(MessageService.class);
    private final JwtHelper jwt = new JwtHelper();
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(
                        withAspects(new UserController(users, addresses, messages)),
                        withAspects(new UnAuthorizedController(users)),
                        withAspects(new AdminUserController(users)),
                        withAspects(new InternalUserController(users, addresses)))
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

    private String buyer() {
        return jwt.createToken(12L, "buyer", 0, 60);
    }

    private String admin() {
        return jwt.createToken(1L, "admin", 1, 60);
    }

    @Test
    void loginAndRegisterDelegate() throws Exception {
        when(users.login(any())).thenReturn(new LoginRetDto("tok", null));
        mvc.perform(post("/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"u\",\"password\":\"p\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").value("tok"));
        mvc.perform(post("/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"u\",\"password\":\"p\",\"nickname\":\"n\",\"mobile\":\"m\",\"campusId\":\"c\"}"))
                .andExpect(status().isCreated());
        verify(users).register(any());
    }

    @Test
    void selfProfileAndUpdate() throws Exception {
        when(users.profile(12L)).thenReturn(new UserInfoDto(12L, "u", "n", null, "m", "c", 0, 0, 100));
        mvc.perform(get("/users/self").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(put("/users/self").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"n\"}"))
                .andExpect(status().isOk());
        verify(users).updateProfile(argThat(u -> u.getId() == 12L), any());
    }

    @Test
    void selfPasswordAndAddressLifecycle() throws Exception {
        when(addresses.list(12L)).thenReturn(List.of());
        mvc.perform(put("/users/self/password").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"old\",\"newPassword\":\"new\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/users/self/addresses").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(post("/users/self/addresses").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regionId\":2,\"addressDetail\":\"3栋\",\"consignee\":\"a\",\"mobile\":\"1\"}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/users/self/addresses/8").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regionId\":2,\"addressDetail\":\"4栋\",\"consignee\":\"a\",\"mobile\":\"1\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/users/self/addresses/8/default").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(delete("/users/self/addresses/8").header("authorization", buyer())).andExpect(status().isOk());

        verify(users).changePassword(any(), any());
        verify(addresses).create(any(), any());
        verify(addresses).update(any(), eq(8L), any());
        verify(addresses).setDefault(any(), eq(8L));
        verify(addresses).delete(any(), eq(8L));
    }

    @Test
    void selfValidationFailures() throws Exception {
        mvc.perform(put("/users/self/password").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/users/self/addresses").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(addresses);
    }

    @Test
    void messageEndpoints() throws Exception {
        when(messages.list(12L)).thenReturn(List.of());
        when(messages.send(any(), any())).thenReturn(new MessageDto("m1", 12L, 3L, null, "hi", java.time.Instant.now()));
        mvc.perform(get("/users/self/messages").header("authorization", buyer())).andExpect(status().isOk());
        mvc.perform(post("/users/self/messages").header("authorization", buyer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"receiverId\":3,\"content\":\"hi\"}"))
                .andExpect(status().isCreated());
        verify(messages).list(12L);
        verify(messages).send(any(), any());
    }

    @Test
    void adminBanAndUnban() throws Exception {
        mvc.perform(put("/admin/users/8/ban").header("authorization", admin())).andExpect(status().isOk());
        mvc.perform(put("/admin/users/8/unban").header("authorization", admin())).andExpect(status().isOk());
        verify(users).ban(any(), eq(8L));
        verify(users).unban(any(), eq(8L));
    }

    @Test
    void businessExceptionMappedByControllerAdvice() throws Exception {
        when(users.profile(12L)).thenThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "no"));
        mvc.perform(get("/users/self").header("authorization", buyer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errmsg").value("no"));
    }
}
