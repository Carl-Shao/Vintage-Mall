package cn.vintage.user.websocket;

import cn.vintage.core.model.UserToken;
import cn.vintage.core.util.JwtHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.util.Date;
import java.util.Map;

/**
 * WebSocket 握手认证：浏览器 WebSocket API 不能设置请求头，因此优先从查询参数
 * {@code ?token=xxx} 读取 JWT，也兼容非浏览器客户端的 authorization 请求头。
 */
@Component
@RequiredArgsConstructor
public class JwtHandshakeInterceptor implements HandshakeInterceptor {
    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_USER_NAME = "userName";
    public static final String ATTR_USER_LEVEL = "userLevel";
    public static final String ATTR_TOKEN_EXPIRES_AT = "tokenExpiresAt";
    public static final String TOKEN_QUERY_PARAM = "token";

    private final JwtHelper jwtHelper;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = resolveToken(request);
        UserToken claims = jwtHelper.verifyTokenAndGetClaims(token);
        if (claims == null || claims.getUserId() == null) {
            reject(response);
            return false;
        }
        attributes.put(ATTR_USER_ID, claims.getUserId());
        attributes.put(ATTR_USER_NAME, claims.getUserName());
        attributes.put(ATTR_USER_LEVEL, claims.getUserLevel());
        Date expireTime = claims.getExpireTime();
        if (expireTime != null) {
            attributes.put(ATTR_TOKEN_EXPIRES_AT, Instant.ofEpochMilli(expireTime.getTime()));
        }
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }

    private String resolveToken(ServerHttpRequest request) {
        String token = UriComponentsBuilder.fromUri(request.getURI()).build()
                .getQueryParams().getFirst(TOKEN_QUERY_PARAM);
        if (!StringUtils.hasText(token)) {
            token = request.getHeaders().getFirst(JwtHelper.LOGIN_TOKEN_KEY);
        }
        if (!StringUtils.hasText(token)) {
            return null;
        }
        token = token.trim();
        if (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            token = token.substring(7).trim();
        }
        return token;
    }

    private void reject(ServerHttpResponse response) {
        if (response instanceof ServletServerHttpResponse servletResponse) {
            servletResponse.getServletResponse().setStatus(HttpStatus.UNAUTHORIZED.value());
        }
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
    }
}
