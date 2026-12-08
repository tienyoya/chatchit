package com.tienngv.chatchit.chat;

import com.tienngv.chatchit.chat.ChatMessage.MessageType;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;

import java.util.Map;

@Controller
public class ChatController {

    static final String PUBLIC_TOPIC = "/topic/public";
    static final String USERNAME_ATTR = "username";

    @MessageMapping("/chat.join")
    @SendTo(PUBLIC_TOPIC)
    public ChatMessage join(@Payload ChatMessage message, SimpMessageHeaderAccessor headers) {
        if (!StringUtils.hasText(message.getSender())) {
            return null;
        }
        String username = message.getSender().strip();
        // Lưu tên vào session để biết ai rời phòng khi mất kết nối
        Map<String, Object> session = headers.getSessionAttributes();
        if (session != null) {
            session.put(USERNAME_ATTR, username);
        }
        return ChatMessage.of(MessageType.JOIN, username, null);
    }

    @MessageMapping("/chat.send")
    @SendTo(PUBLIC_TOPIC)
    public ChatMessage send(@Payload ChatMessage message, SimpMessageHeaderAccessor headers) {
        Map<String, Object> session = headers.getSessionAttributes();
        Object username = session == null ? null : session.get(USERNAME_ATTR);
        if (username == null || !StringUtils.hasText(message.getContent())) {
            return null; // chưa join hoặc tin rỗng thì bỏ qua
        }
        return ChatMessage.of(MessageType.CHAT, username.toString(), message.getContent().strip());
    }
}
