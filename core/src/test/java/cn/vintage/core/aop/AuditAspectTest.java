package cn.vintage.core.aop;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditAspectTest {

    @SuppressWarnings("unused")
    static class Target {
        public String secured(@LoginUser UserDto user) {
            return "ok";
        }

        public String mixed(@LoginUser UserDto user, Long plain) {
            return "ok";
        }

        public String untouched(String value) {
            return value;
        }
    }

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    private ProceedingJoinPoint joinPoint(String token, Object[] args) throws Exception {
        return joinPoint(token, args, Target.class.getMethod("secured", UserDto.class));
    }

    private ProceedingJoinPoint joinPoint(String token, Object[] args, Method method) throws Exception {
        var request = new MockHttpServletRequest();
        if (token != null) request.addHeader(JwtHelper.LOGIN_TOKEN_KEY, token);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        var signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(method);

        var jp = mock(ProceedingJoinPoint.class);
        when(jp.getSignature()).thenReturn(signature);
        when(jp.getArgs()).thenReturn(args);
        return jp;
    }

    @Test
    void noTokenIsRejectedAsNeedLogin() throws Throwable {
        var ex = assertThrows(BusinessException.class,
                () -> new AuditAspect().aroundAudit(joinPoint(null, new Object[]{null})));
        assertEquals(ReturnNo.AUTH_NEED_LOGIN, ex.getErrno());
    }

    @Test
    void invalidTokenIsRejected() throws Throwable {
        var ex = assertThrows(BusinessException.class,
                () -> new AuditAspect().aroundAudit(joinPoint("garbage", new Object[]{null})));
        assertEquals(ReturnNo.AUTH_INVALID_JWT, ex.getErrno());
    }

    @Test
    void tokenWithoutUserIdIsRejectedAsNeedLogin() throws Throwable {
        String token = JWT.create()
                .withHeader(Map.of("alg", "HS256", "typ", "JWT"))
                .withNullClaim("userId")
                .withClaim("userName", "buyer")
                .withClaim("userLevel", 0)
                .withIssuer("OOAD")
                .withSubject("this is a token")
                .withAudience("MINIAPP")
                .withIssuedAt(new Date())
                .withExpiresAt(new Date(System.currentTimeMillis() + 60_000))
                .sign(Algorithm.HMAC256("Role-Privilege-Token"));
        var ex = assertThrows(BusinessException.class,
                () -> new AuditAspect().aroundAudit(joinPoint(token, new Object[]{null})));
        assertEquals(ReturnNo.AUTH_NEED_LOGIN, ex.getErrno());
    }

    @Test
    void validTokenInjectsLoginUserArgument() throws Throwable {
        String token = new JwtHelper().createToken(7L, "buyer", 1, 60);
        var args = new Object[]{null};
        var jp = joinPoint(token, args);
        when(jp.proceed(args)).thenReturn("ok");

        assertEquals("ok", new AuditAspect().aroundAudit(jp));
        var user = (UserDto) args[0];
        assertEquals(Long.valueOf(7L), user.getId());
        assertEquals("buyer", user.getName());
        assertEquals(Integer.valueOf(1), user.getUserLevel());
    }

    @Test
    void skipsParametersWithoutLoginUserAnnotation() throws Throwable {
        String token = new JwtHelper().createToken(7L, "buyer", 0, 60);
        var args = new Object[]{null, 5L};
        var jp = joinPoint(token, args, Target.class.getMethod("mixed", UserDto.class, Long.class));
        when(jp.proceed(args)).thenReturn("ok");

        assertEquals("ok", new AuditAspect().aroundAudit(jp));
        assertNotNull(args[0]);
        assertEquals(5L, args[1]);

        var plainArgs = new Object[]{"raw"};
        var plainJp = joinPoint(token, plainArgs, Target.class.getMethod("untouched", String.class));
        when(plainJp.proceed(plainArgs)).thenReturn("raw");
        assertEquals("raw", new AuditAspect().aroundAudit(plainJp));
    }

    @Test
    void propagatesProceedException() throws Throwable {
        String token = new JwtHelper().createToken(7L, "buyer", 0, 60);
        var args = new Object[]{null};
        var jp = joinPoint(token, args);
        var boom = new IllegalStateException("downstream");
        when(jp.proceed(args)).thenThrow(boom);

        assertSame(boom, assertThrows(IllegalStateException.class,
                () -> new AuditAspect().aroundAudit(jp)));
    }
}
