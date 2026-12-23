package cn.vintage.core.config;

import cn.vintage.core.util.JwtHelper;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;

class OpenFeignHeaderInterceptorTest {

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void interceptorCopiesHeadersAndStampsAdminToken() {
        var request = new MockHttpServletRequest();
        request.addHeader("X-Custom", "v1");
        request.addHeader("authorization", "stale-user-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        var template = new RequestTemplate();
        new OpenFeignHeaderInterceptor().apply(template);

        var headers = template.headers();
        assertEquals("v1", first(headers.get("X-Custom")));
        String stamped = first(headers.get("authorization"));
        assertNotEquals("stale-user-token", stamped);
        var claims = new JwtHelper().verifyTokenAndGetClaims(stamped);
        assertNotNull(claims);
        assertEquals("admin", claims.getUserName());
        assertEquals(Integer.valueOf(1), claims.getUserLevel());
    }

    @Test
    void interceptorIsNoOpWithoutRequestContext() {
        var template = new RequestTemplate();
        new OpenFeignHeaderInterceptor().apply(template);
        assertFalse(template.headers().containsKey("authorization"));
    }

    private String first(Collection<String> values) {
        assertNotNull(values);
        assertFalse(values.isEmpty());
        return values.iterator().next();
    }
}
