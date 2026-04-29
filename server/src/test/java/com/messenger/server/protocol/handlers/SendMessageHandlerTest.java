package com.messenger.server.protocol.handlers;

import com.messenger.server.dto.Message;
import com.messenger.server.dto.MessageType;
import com.messenger.server.repository.InMemoryUserRepository;
import com.messenger.server.service.SessionRegistry;
import com.messenger.server.transport.RecordingChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class SendMessageHandlerTest {

    private static final long FIXED_MS = 1_700_000_000_000L;
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.ofEpochMilli(FIXED_MS), ZoneId.systemDefault());

    private SessionRegistry registry;
    private SendMessageHandler handler;

    @BeforeEach
    void setUp() {
        InMemoryUserRepository users = new InMemoryUserRepository()
                .put("alice", "h").put("bob", "h").put("carol", "h");
        registry = new SessionRegistry(users);
        handler = new SendMessageHandler(registry, FIXED_CLOCK);
    }

    @Test
    void handler_advertisesMessageType_andRequiresAuth() {
        assertThat(handler.type()).isEqualTo(MessageType.MESSAGE);
        assertThat(handler.requiresAuthentication()).isTrue();
    }

    @Test
    void send_routesToRecipient_andEchoesToSenderWithServerTimestamp() {
        RecordingChannel alice = new RecordingChannel("alice");
        RecordingChannel bob   = new RecordingChannel("bob");
        registry.register("alice", alice);
        registry.register("bob", bob);
        bob.sent().clear();
        alice.sent().clear();

        handler.handle(chat("bob", "hello"), alice);

        assertThat(bob.sent()).singleElement()
                .satisfies(m -> {
                    assertThat(m.getType()).isEqualTo(MessageType.MESSAGE);
                    assertThat(m.getFrom()).isEqualTo("alice");
                    assertThat(m.getTo()).isEqualTo("bob");
                    assertThat(m.getText()).isEqualTo("hello");
                    assertThat(m.getTimestamp()).isEqualTo(FIXED_MS);
                });
        assertThat(alice.sent()).singleElement()
                .satisfies(m -> assertThat(m.getTimestamp()).isEqualTo(FIXED_MS));
    }

    @Test
    void send_dropsSilently_whenRecipientOffline_butStillEchoesToSender() {
        RecordingChannel alice = new RecordingChannel("alice");
        registry.register("alice", alice);
        alice.sent().clear();

        handler.handle(chat("ghost", "anyone there?"), alice);

        assertThat(alice.sent()).singleElement()
                .matches(m -> "ghost".equals(m.getTo()));
    }

    @Test
    void send_rejectsBlankRecipient() {
        RecordingChannel alice = new RecordingChannel("alice");
        registry.register("alice", alice);
        alice.sent().clear();

        handler.handle(chat("   ", "hi"), alice);

        assertThat(alice.lastSent().getType()).isEqualTo(MessageType.ERROR);
    }

    @Test
    void send_rejectsEmptyText() {
        RecordingChannel alice = new RecordingChannel("alice");
        registry.register("alice", alice);
        alice.sent().clear();

        handler.handle(chat("bob", ""), alice);

        assertThat(alice.lastSent().getType()).isEqualTo(MessageType.ERROR);
    }

    private static Message chat(String to, String text) {
        Message m = new Message();
        m.setType(MessageType.MESSAGE);
        m.setTo(to);
        m.setText(text);
        return m;
    }
}
