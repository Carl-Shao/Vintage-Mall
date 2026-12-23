package cn.vintage.user.websocket;

import cn.vintage.user.service.dto.MessageDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 将落库后的消息封装成帧推送给收发双方的所有在线连接。
 * 推送失败只记录日志，不影响消息已经持久化的事实，接收方可通过 REST 拉取历史。
 */
@Component
@RequiredArgsConstructor
public class MessageNotifier {
    private static final Logger logger = LoggerFactory.getLogger(MessageNotifier.class);

    private final MessageSessionRegistry registry;
    private final ObjectMapper objectMapper;

    public void push(MessageDto message) {
        String payload = serialize(MessageFrame.ofMessage(message));
        if (payload == null) {
            return;
        }
        registry.sendToUser(message.receiverId(), payload);
        if (!message.senderId().equals(message.receiverId())) {
            registry.sendToUser(message.senderId(), payload);
        }
    }

    public void sendError(Long userId, String sessionId, int errno, String message) {
        String payload = serialize(MessageFrame.ofError(errno, message));
        if (payload != null) {
            registry.sendToSession(userId, sessionId, payload);
        }
    }

    private String serialize(MessageFrame frame) {
        try {
            return objectMapper.writeValueAsString(frame);
        } catch (JsonProcessingException ex) {
            logger.error("序列化 WebSocket 消息失败: {}", ex.getMessage());
            return null;
        }
    }
}
