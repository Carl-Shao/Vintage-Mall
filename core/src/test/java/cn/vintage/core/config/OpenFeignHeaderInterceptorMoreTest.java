package cn.vintage.core.config;

import cn.vintage.core.util.JwtHelper;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpenFeignHeaderInterceptorMoreTest {

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void skipsRequestWithoutHeaderEnumeration() {
        var request = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(request.getHeaderNames()).thenReturn(null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        var template = new RequestTemplate();
        new OpenFeignHeaderInterceptor().apply(template);

        assertTrue(template.headers().isEmpty());
    }

    @Test
    void skipsHopByHopHeadersAndPreservesAlreadySetHeaders() {
        var request = new MockHttpServletRequest();
        request.addHeader("Content-Length", "123");
        request.addHeader("Transfer-Encoding", "chunked");
        request.addHeader("authorization", "old");
        request.addHeader("X-Keep", "from-request");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        var template = new RequestTemplate();
        template.header("X-Keep", "already-set");
        new OpenFeignHeaderInterceptor().apply(template);

        var headers = template.headers();
        assertFalse(headers.containsKey("Content-Length"));
        assertFalse(headers.containsKey("Transfer-Encoding"));
        assertFalse(headers.containsKey("Transfer-Encoding".toLowerCase()));
        assertEquals("already-set", headers.get("X-Keep").iterator().next());
        String stamped = headers.get("authorization").iterator().next();
        assertNotNull(new JwtHelper().verifyTokenAndGetClaims(stamped));
    }
}
