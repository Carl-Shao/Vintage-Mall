package cn.vintage.user.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线用户 WebSocket 连接表：一个用户允许多个连接（多标签页/多端）。
 * 单实例内存存储；多实例部署时需要配合 Redis Pub/Sub 等广播机制。
 */
@Component
public class MessageSessionRegistry {
    private static final Logger logger = LoggerFactory.getLogger(MessageSessionRegistry.class);
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int BUFFER_SIZE_LIMIT_BYTES = 64 * 1024;

    private final ConcurrentHashMap<Long, ConcurrentHashMap<String, WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public void register(Long userId, WebSocketSession session) {
        if (userId == null || session == null || !session.isOpen()) {
            return;
        }
        String sessionId = session.getId();
        WebSocketSession decorated = new ConcurrentWebSocketSessionDecorator(
                session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT_BYTES);
        sessions.compute(userId, (id, userSessions) -> {
            ConcurrentHashMap<String, WebSocketSession> target =
                    userSessions == null ? new ConcurrentHashMap<>() : userSessions;
            target.put(sessionId, decorated);
            return target;
        });
    }

    public void unregister(Long userId, String sessionId) {
        if (userId == null || sessionId == null) {
            return;
        }
        sessions.computeIfPresent(userId, (id, userSessions) -> {
            userSessions.remove(sessionId);
            return userSessions.isEmpty() ? null : userSessions;
        });
    }

    public void sendToUser(Long userId, String payload) {
        if (userId == null) {
            return;
        }
        ConcurrentHashMap<String, WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions == null) {
            return;
        }
        for (WebSocketSession session : userSessions.values()) {
            send(userId, session, payload);
        }
    }

    public void sendToSession(Long userId, String sessionId, String payload) {
        if (userId == null || sessionId == null) {
            return;
        }
        ConcurrentHashMap<String, WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions == null) {
            return;
        }
        WebSocketSession session = userSessions.get(sessionId);
        if (session != null) {
            send(userId, session, payload);
        }
    }

    private void send(Long userId, WebSocketSession session, String payload) {
        if (!session.isOpen()) {
            unregister(userId, session.getId());
            return;
        }
        try {
            session.sendMessage(new TextMessage(payload));
        } catch (IOException | RuntimeException ex) {
            logger.warn("推送 WebSocket 消息失败, userId={}, sessionId={}: {}",
                    userId, session.getId(), ex.getMessage());
            unregister(userId, session.getId());
            closeQuietly(session);
        }
    }

    private void closeQuietly(WebSocketSession session) {
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.SESSION_NOT_RELIABLE);
            }
        } catch (IOException ex) {
            logger.debug("关闭 WebSocket 连接失败: {}", ex.getMessage());
        }
    }
}
