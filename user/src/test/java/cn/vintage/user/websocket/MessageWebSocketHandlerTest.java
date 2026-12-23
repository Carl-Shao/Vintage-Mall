package cn.vintage.user.websocket;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.MessageVo;
import cn.vintage.user.service.MessageService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MessageWebSocketHandlerTest {
    private final MessageSessionRegistry registry = new MessageSessionRegistry();
    private final MessageService messageService = mock(MessageService.class);
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    private final MessageNotifier notifier = new MessageNotifier(registry, mapper);
    private final MessageWebSocketHandler handler =
            new MessageWebSocketHandler(registry, messageService, notifier, mapper);

    @AfterEach
    void tearDown() {
        handler.shutdown();
    }

    private WebSocketSession authenticatedSession(String sessionId, long userId) {
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put(JwtHandshakeInterceptor.ATTR_USER_ID, userId);
        attributes.put(JwtHandshakeInterceptor.ATTR_USER_NAME, "buyer");
        attributes.put(JwtHandshakeInterceptor.ATTR_USER_LEVEL, 0);
        when(session.getId()).thenReturn(sessionId);
        when(session.isOpen()).thenReturn(true);
        when(session.getAttributes()).thenReturn(attributes);
        return session;
    }

    @Test
    void sendsMessageUsingAuthenticatedSenderInsteadOfClientSuppliedIdentity() {
        WebSocketSession sender = authenticatedSession("s1", 7L);
        handler.afterConnectionEstablished(sender);

        handler.handleTextMessage(sender, new TextMessage(
                "{\"receiverId\":3,\"productId\":9,\"content\":\"hello\",\"senderId\":999}"));

        ArgumentCaptor<UserDto> userCaptor = ArgumentCaptor.forClass(UserDto.class);
        ArgumentCaptor<MessageVo> voCaptor = ArgumentCaptor.forClass(MessageVo.class);
        verify(messageService).send(userCaptor.capture(), voCaptor.capture());
        assertEquals(7L, userCaptor.getValue().getId());
        assertEquals("buyer", userCaptor.getValue().getName());
        assertEquals(3L, voCaptor.getValue().getReceiverId());
        assertEquals(9L, voCaptor.getValue().getProductId());
        assertEquals("hello", voCaptor.getValue().getContent());
    }

    @Test
    void returnsErrorFramesForInvalidJsonAndValidationFailures() throws Exception {
        WebSocketSession sender = authenticatedSession("s1", 7L);
        handler.afterConnectionEstablished(sender);

        handler.handleTextMessage(sender, new TextMessage("not-json"));
        handler.handleTextMessage(sender, new TextMessage("{\"content\":\"hi\"}"));

        ArgumentCaptor<TextMessage> captor = ArgumentCaptor.forClass(TextMessage.class);
        verify(sender, times(2)).sendMessage(captor.capture());
        for (TextMessage frame : captor.getAllValues()) {
            JsonNode node = mapper.readTree(frame.getPayload());
            assertEquals("error", node.get("type").asText());
            assertEquals(ReturnNo.FIELD_NOTVALID.getErrNo(), node.get("errno").asInt());
        }
        verifyNoInteractions(messageService);
    }

    @Test
    void mapsBusinessExceptionToErrorFrame() throws Exception {
        WebSocketSession sender = authenticatedSession("s1", 7L);
        handler.afterConnectionEstablished(sender);
        when(messageService.send(any(), any()))
                .thenThrow(new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "用户不存在"));

        handler.handleTextMessage(sender, new TextMessage("{\"receiverId\":99,\"content\":\"hi\"}"));

        ArgumentCaptor<TextMessage> captor = ArgumentCaptor.forClass(TextMessage.class);
        verify(sender).sendMessage(captor.capture());
        JsonNode node = mapper.readTree(captor.getValue().getPayload());
        assertEquals("error", node.get("type").asText());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST.getErrNo(), node.get("errno").asInt());
        assertEquals("用户不存在", node.get("message").asText());
    }

    @Test
    void pushesPersistedMessageToReceiverAndSenderSessions() throws Exception {
        WebSocketSession sender = authenticatedSession("sender", 7L);
        WebSocketSession receiver = authenticatedSession("receiver", 8L);
        WebSocketSession otherTab = authenticatedSession("sender-2", 7L);
        registry.register(7L, sender);
        registry.register(7L, otherTab);
        registry.register(8L, receiver);

        notifier.push(new cn.vintage.user.service.dto.MessageDto(
                "m1", 7L, 8L, 9L, "hi", java.time.Instant.parse("2026-12-23T00:00:00Z")));

        verify(receiver).sendMessage(any(TextMessage.class));
        verify(sender).sendMessage(any(TextMessage.class));
        verify(otherTab).sendMessage(any(TextMessage.class));
        ArgumentCaptor<TextMessage> captor = ArgumentCaptor.forClass(TextMessage.class);
        verify(receiver).sendMessage(captor.capture());
        JsonNode node = mapper.readTree(captor.getValue().getPayload());
        assertEquals("message", node.get("type").asText());
        assertEquals("m1", node.get("data").get("id").asText());
        assertEquals("hi", node.get("data").get("content").asText());
    }
}
