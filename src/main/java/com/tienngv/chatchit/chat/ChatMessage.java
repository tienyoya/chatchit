package com.tienngv.chatchit.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    public enum MessageType {
        JOIN, CHAT, LEAVE
    }

    private MessageType type;
    private String sender;
    private String content;
    private Instant timestamp;

    public static ChatMessage of(MessageType type, String sender, String content) {
        return new ChatMessage(type, sender, content, Instant.now());
    }
}
