package cn.vintage.user.websocket;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.MessageVo;
import cn.vintage.user.service.MessageService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * 聊天 WebSocket 入口。
 * 上行帧：{"receiverId":8,"productId":9,"content":"hello"}
 * 消息持久化由 MessageService 完成，提交后由 MessageNotifier 推送。
 */
@Component
@RequiredArgsConstructor
public class MessageWebSocketHandler extends TextWebSocketHandler {
    private static final Logger logger = LoggerFactory.getLogger(MessageWebSocketHandler.class);

    private final MessageSessionRegistry registry;
    private final MessageService messageService;
    private final MessageNotifier notifier;
    private final ObjectMapper objectMapper;

    private final ScheduledExecutorService expiryScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "user-ws-token-expiry");
        thread.setDaemon(true);
        return thread;
    });
    private final ConcurrentMap<String, ScheduledFuture<?>> expiryTasks = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = userId(session);
        if (userId == null) {
            closeQuietly(session, CloseStatus.POLICY_VIOLATION.withReason("unauthorized"));
            return;
        }
        registry.register(userId, session);
        scheduleExpiry(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Long senderId = userId(session);
        if (senderId == null) {
            closeQuietly(session, CloseStatus.POLICY_VIOLATION.withReason("unauthorized"));
            return;
        }
        try {
            MessageVo vo = objectMapper.readValue(message.getPayload(), MessageVo.class);
            validate(vo);
            messageService.send(sender(session, senderId), vo);
        } catch (JsonProcessingException ex) {
            notifier.sendError(senderId, session.getId(), ReturnNo.FIELD_NOTVALID.getErrNo(), "消息格式错误");
        } catch (BusinessException ex) {
            notifier.sendError(senderId, session.getId(), ex.getErrno().getErrNo(), ex.getMessage());
        } catch (RuntimeException ex) {
            logger.error("处理 WebSocket 消息失败, userId={}: {}", senderId, ex.getMessage(), ex);
            notifier.sendError(senderId, session.getId(), ReturnNo.INTERNAL_SERVER_ERR.getErrNo(), "消息发送失败");
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        logger.warn("WebSocket 传输异常, sessionId={}: {}", session.getId(), exception.getMessage());
        Long userId = userId(session);
        if (userId != null) {
            registry.unregister(userId, session.getId());
        }
        cancelExpiry(session.getId());
        closeQuietly(session, CloseStatus.SERVER_ERROR);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = userId(session);
        if (userId != null) {
            registry.unregister(userId, session.getId());
        }
        cancelExpiry(session.getId());
    }

    private void validate(MessageVo vo) {
        if (vo.getReceiverId() == null) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "receiverId不能为空");
        }
        if (vo.getContent() == null || vo.getContent().isBlank()) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "content不能为空");
        }
    }

    private UserDto sender(WebSocketSession session, Long senderId) {
        Map<String, Object> attributes = session.getAttributes();
        return new UserDto(senderId,
                (String) attributes.get(JwtHandshakeInterceptor.ATTR_USER_NAME),
                (Integer) attributes.get(JwtHandshakeInterceptor.ATTR_USER_LEVEL));
    }

    private Long userId(WebSocketSession session) {
        Object value = session.getAttributes().get(JwtHandshakeInterceptor.ATTR_USER_ID);
        return value instanceof Long id ? id : null;
    }

    private void scheduleExpiry(WebSocketSession session) {
        Object value = session.getAttributes().get(JwtHandshakeInterceptor.ATTR_TOKEN_EXPIRES_AT);
        if (!(value instanceof Instant expiresAt) || !session.isOpen()) {
            return;
        }
        long delayMs = Math.max(0L, Duration.between(Instant.now(), expiresAt).toMillis());
        ScheduledFuture<?> future = expiryScheduler.schedule(() -> {
            expiryTasks.remove(session.getId());
            closeQuietly(session, CloseStatus.POLICY_VIOLATION.withReason("token expired"));
        }, delayMs, TimeUnit.MILLISECONDS);
        ScheduledFuture<?> previous = expiryTasks.put(session.getId(), future);
        if (previous != null) {
            previous.cancel(false);
        }
        if (!session.isOpen()) {
            cancelExpiry(session.getId());
        }
    }

    private void cancelExpiry(String sessionId) {
        ScheduledFuture<?> future = expiryTasks.remove(sessionId);
        if (future != null) {
            future.cancel(false);
        }
    }

    private void closeQuietly(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) {
                session.close(status);
            }
        } catch (IOException ex) {
            logger.debug("关闭 WebSocket 连接失败, sessionId={}: {}", session.getId(), ex.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        expiryTasks.values().forEach(future -> future.cancel(false));
        expiryTasks.clear();
        expiryScheduler.shutdownNow();
    }
}
