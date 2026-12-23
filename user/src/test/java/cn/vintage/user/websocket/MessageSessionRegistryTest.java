package cn.vintage.user.websocket;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MessageSessionRegistryTest {
    private final MessageSessionRegistry registry = new MessageSessionRegistry();

    private WebSocketSession session(String id) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        when(session.isOpen()).thenReturn(true);
        return session;
    }

    @Test
    void sendsToAllSessionsOfAUserAndStopsAfterUnregister() throws Exception {
        WebSocketSession first = session("s1");
        WebSocketSession second = session("s2");
        WebSocketSession other = session("s3");
        registry.register(7L, first);
        registry.register(7L, second);
        registry.register(8L, other);

        registry.sendToUser(7L, "hello");
        verify(first).sendMessage(any(TextMessage.class));
        verify(second).sendMessage(any(TextMessage.class));
        verify(other, never()).sendMessage(any(TextMessage.class));

        registry.unregister(7L, "s1");
        registry.sendToUser(7L, "again");

        ArgumentCaptor<TextMessage> captor = ArgumentCaptor.forClass(TextMessage.class);
        verify(second, times(2)).sendMessage(captor.capture());
        List<TextMessage> messages = captor.getAllValues();
        assertEquals("hello", messages.get(0).getPayload());
        assertEquals("again", messages.get(1).getPayload());
        verify(first, times(1)).sendMessage(any(TextMessage.class));
    }

    @Test
    void ignoresClosedSessionsAndSendsToSingleSession() throws Exception {
        WebSocketSession closed = mock(WebSocketSession.class);
        when(closed.getId()).thenReturn("closed");
        when(closed.isOpen()).thenReturn(false);
        registry.register(7L, closed);
        registry.sendToUser(7L, "hello");
        verify(closed, never()).sendMessage(any(TextMessage.class));

        WebSocketSession open = session("open");
        registry.register(7L, open);
        registry.sendToSession(7L, "open", "only-me");
        verify(open).sendMessage(any(TextMessage.class));
        registry.sendToSession(7L, "unknown", "ignored");
        verify(open, times(1)).sendMessage(any(TextMessage.class));

        when(open.isOpen()).thenReturn(false);
        registry.sendToUser(7L, "dropped");
        verify(open, times(1)).sendMessage(any(TextMessage.class));
    }
}
