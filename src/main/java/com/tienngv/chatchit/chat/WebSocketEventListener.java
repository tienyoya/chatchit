package com.tienngv.chatchit.chat;

import com.tienngv.chatchit.chat.ChatMessage.MessageType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private final SimpMessageSendingOperations messagingTemplate;

    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        Map<String, Object> session = StompHeaderAccessor.wrap(event.getMessage()).getSessionAttributes();
        Object username = session == null ? null : session.get(ChatController.USERNAME_ATTR);
        if (username != null) {
            log.info("{} đã rời phòng", username);
            messagingTemplate.convertAndSend(ChatController.PUBLIC_TOPIC,
                    ChatMessage.of(MessageType.LEAVE, username.toString(), null));
        }
    }
}
