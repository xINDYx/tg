package com.messenger.server.protocol;

import com.messenger.server.dto.Message;
import com.messenger.server.dto.MessageType;
import com.messenger.server.transport.RecordingChannel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MessageDispatcherTest {

    @Test
    void dispatch_routesToHandler_byType() {
        AtomicInteger calls = new AtomicInteger();
        MessageDispatcher dispatcher = new MessageDispatcher(List.of(
                handler(MessageType.LOGIN, false, (m, c) -> calls.incrementAndGet())
        ));

        Message msg = new Message();
        msg.setType(MessageType.LOGIN);
        dispatcher.dispatch(msg, new RecordingChannel());

        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void dispatch_repliesError_whenTypeMissing() {
        MessageDispatcher dispatcher = new MessageDispatcher(List.of());
        RecordingChannel ch = new RecordingChannel();

        dispatcher.dispatch(new Message(), ch);

        assertThat(ch.lastSent().getType()).isEqualTo(MessageType.ERROR);
        assertThat(ch.lastSent().getText()).contains("type");
    }

    @Test
    void dispatch_repliesError_whenHandlerUnknownAndAuthenticated() {
        MessageDispatcher dispatcher = new MessageDispatcher(List.of());
        RecordingChannel ch = new RecordingChannel("alice");

        Message msg = new Message();
        msg.setType("WHATEVER");
        dispatcher.dispatch(msg, ch);

        assertThat(ch.lastSent().getType()).isEqualTo(MessageType.ERROR);
        assertThat(ch.lastSent().getText()).contains("Unknown");
    }

    @Test
    void dispatch_repliesError_whenAuthenticationRequiredButMissing() {
        MessageDispatcher dispatcher = new MessageDispatcher(List.of(
                handler(MessageType.MESSAGE, true, (m, c) -> { throw new AssertionError("must not run"); })
        ));
        RecordingChannel ch = new RecordingChannel(); // not authenticated

        Message msg = new Message();
        msg.setType(MessageType.MESSAGE);
        dispatcher.dispatch(msg, ch);

        assertThat(ch.lastSent().getType()).isEqualTo(MessageType.ERROR);
        assertThat(ch.lastSent().getText()).isEqualTo("Login required");
    }

    @Test
    void dispatch_passesThrough_whenAuthenticationRequiredAndPresent() {
        AtomicInteger calls = new AtomicInteger();
        MessageDispatcher dispatcher = new MessageDispatcher(List.of(
                handler(MessageType.MESSAGE, true, (m, c) -> calls.incrementAndGet())
        ));
        Message msg = new Message();
        msg.setType(MessageType.MESSAGE);
        dispatcher.dispatch(msg, new RecordingChannel("alice"));

        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void constructor_rejectsDuplicateHandlers() {
        assertThatThrownBy(() -> new MessageDispatcher(List.of(
                handler(MessageType.LOGIN, false, (m, c) -> {}),
                handler(MessageType.LOGIN, false, (m, c) -> {})
        ))).isInstanceOf(IllegalStateException.class)
           .hasMessageContaining(MessageType.LOGIN);
    }

    private static MessageHandler handler(String type, boolean auth, MessageHandlerFn fn) {
        return new MessageHandler() {
            @Override public String type() { return type; }
            @Override public boolean requiresAuthentication() { return auth; }
            @Override public void handle(Message m, com.messenger.server.transport.ClientChannel c) { fn.accept(m, c); }
        };
    }

    @FunctionalInterface
    private interface MessageHandlerFn {
        void accept(Message msg, com.messenger.server.transport.ClientChannel ch);
    }
}
