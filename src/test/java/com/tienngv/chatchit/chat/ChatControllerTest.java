package com.tienngv.chatchit.chat;

import com.tienngv.chatchit.chat.ChatMessage.MessageType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatControllerTest {

    @LocalServerPort
    int port;

    WebSocketStompClient stompClient;
    StompSession session;
    final BlockingQueue<ChatMessage> received = new LinkedBlockingQueue<>();

    @BeforeEach
    void connect() throws Exception {
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());
        session = stompClient.connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
        session.subscribe("/topic/public", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ChatMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((ChatMessage) payload);
            }
        });
    }

    @AfterEach
    void disconnect() {
        session.disconnect();
        stompClient.stop();
    }

    @Test
    void joinThenSendBroadcastsToPublicTopic() throws Exception {
        session.send("/app/chat.join", new ChatMessage(null, "  Tien  ", null, null));
        ChatMessage joined = received.poll(5, TimeUnit.SECONDS);
        assertThat(joined).isNotNull();
        assertThat(joined.getType()).isEqualTo(MessageType.JOIN);
        assertThat(joined.getSender()).isEqualTo("Tien");

        // sender client gửi lên bị bỏ qua, server dùng tên đã lưu lúc join
        session.send("/app/chat.send", new ChatMessage(null, "hacker", "Xin chào", null));
        ChatMessage chat = received.poll(5, TimeUnit.SECONDS);
        assertThat(chat).isNotNull();
        assertThat(chat.getType()).isEqualTo(MessageType.CHAT);
        assertThat(chat.getSender()).isEqualTo("Tien");
        assertThat(chat.getContent()).isEqualTo("Xin chào");
        assertThat(chat.getTimestamp()).isNotNull();
    }

    @Test
    void sendWithoutJoinIsIgnored() throws Exception {
        session.send("/app/chat.send", new ChatMessage(null, null, "spam", null));
        assertThat(received.poll(1, TimeUnit.SECONDS)).isNull();
    }
}
