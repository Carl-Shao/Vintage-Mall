package cn.vintage.user.websocket;

import cn.vintage.core.util.JwtHelper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.socket.WebSocketHandler;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class JwtHandshakeInterceptorTest {
    private final JwtHelper jwt = new JwtHelper();
    private final JwtHandshakeInterceptor interceptor = new JwtHandshakeInterceptor(jwt);
    private final WebSocketHandler handler = mock(WebSocketHandler.class);

    private ServerHttpRequest request(String token) {
        MockHttpServletRequest servletRequest = new MockHttpServletRequest("GET", "/ws/messages");
        if (token != null) {
            servletRequest.setQueryString("token=" + token);
        }
        return new ServletServerHttpRequest(servletRequest);
    }

    private ServerHttpResponse toResponse(MockHttpServletResponse servletResponse) {
        return new ServletServerHttpResponse(servletResponse);
    }

    @Test
    void acceptsTokenFromQueryParameterAndStoresClaims() {
        String token = jwt.createToken(7L, "buyer", 0, 60);
        var servletResponse = new MockHttpServletResponse();
        Map<String, Object> attributes = new HashMap<>();

        assertTrue(interceptor.beforeHandshake(request(token), toResponse(servletResponse), handler, attributes));
        assertEquals(7L, attributes.get(JwtHandshakeInterceptor.ATTR_USER_ID));
        assertEquals("buyer", attributes.get(JwtHandshakeInterceptor.ATTR_USER_NAME));
        assertEquals(0, attributes.get(JwtHandshakeInterceptor.ATTR_USER_LEVEL));
        assertTrue(attributes.get(JwtHandshakeInterceptor.ATTR_TOKEN_EXPIRES_AT) instanceof Instant);
    }

    @Test
    void acceptsTokenFromAuthorizationHeaderWithBearerPrefix() {
        String token = jwt.createToken(8L, "seller", 1, 60);
        MockHttpServletRequest servletRequest = new MockHttpServletRequest("GET", "/ws/messages");
        servletRequest.addHeader("authorization", "Bearer " + token);
        ServerHttpRequest request = new ServletServerHttpRequest(servletRequest);
        var servletResponse = new MockHttpServletResponse();
        Map<String, Object> attributes = new HashMap<>();

        assertTrue(interceptor.beforeHandshake(request, toResponse(servletResponse), handler, attributes));
        assertEquals(8L, attributes.get(JwtHandshakeInterceptor.ATTR_USER_ID));
        assertEquals(1, attributes.get(JwtHandshakeInterceptor.ATTR_USER_LEVEL));
        interceptor.afterHandshake(request, toResponse(servletResponse), handler, null);
    }

    @Test
    void rejectsMissingInvalidAndExpiredTokensWithUnauthorized() {
        for (String token : new String[]{
                null,
                "not-a-jwt",
                jwt.createToken(7L, "buyer", 0, -1)}) {
            var servletResponse = new MockHttpServletResponse();
            Map<String, Object> attributes = new HashMap<>();
            assertFalse(interceptor.beforeHandshake(request(token), toResponse(servletResponse), handler, attributes));
            assertEquals(HttpStatus.UNAUTHORIZED.value(), servletResponse.getStatus());
            assertTrue(attributes.isEmpty());
        }
    }
}
