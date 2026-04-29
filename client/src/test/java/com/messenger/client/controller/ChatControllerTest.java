package com.messenger.client.controller;

import com.messenger.client.model.ChatMessage;
import com.messenger.client.model.ChatModel;
import com.messenger.client.model.Contact;
import com.messenger.client.network.ConnectionListener;
import com.messenger.client.network.Messenger;
import com.messenger.client.protocol.Message;
import com.messenger.client.protocol.MessageType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChatControllerTest {

    private static final long FIXED_MS = 1_700_000_000_000L;
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.ofEpochMilli(FIXED_MS), ZoneId.systemDefault());

    private FakeMessenger messenger;
    private ChatModel model;
    private RecordingView view;
    private ChatController controller;

    @BeforeEach
    void setUp() {
        messenger = new FakeMessenger("alice");
        model = new ChatModel("alice");
        model.setContacts(List.of(new Contact("bob", true), new Contact("carol", false)));
        view = new RecordingView();
        controller = new ChatController(messenger, model, view, FIXED_CLOCK);
    }

    @Test
    void start_subscribesToMessenger() {
        controller.start();

        assertThat(messenger.subscribedListener).isSameAs(controller);
    }

    @Test
    void sendMessage_appendsToHistory_pushesOnWire_andNotifiesView() {
        controller.sendMessage("bob", "hi");

        assertThat(model.getHistory("bob")).singleElement()
                .satisfies(m -> {
                    assertThat(m.getSender()).isEqualTo("alice");
                    assertThat(m.getText()).isEqualTo("hi");
                    assertThat(m.getTimestamp()).isEqualTo(FIXED_MS);
                });
        assertThat(messenger.sentFrames).singleElement()
                .satisfies(f -> {
                    assertThat(f.getType()).isEqualTo(MessageType.MESSAGE);
                    assertThat(f.getTo()).isEqualTo("bob");
                    assertThat(f.getText()).isEqualTo("hi");
                });
        assertThat(view.outgoing).containsExactly("bob:hi");
    }

    @Test
    void sendMessage_ignoresBlankText_andBlankRecipient() {
        controller.sendMessage("bob", "");
        controller.sendMessage("", "hi");
        controller.sendMessage("   ", "hi");

        assertThat(messenger.sentFrames).isEmpty();
        assertThat(view.outgoing).isEmpty();
    }

    @Test
    void onMessage_skipsServerEcho_ofOurOwnOutbound() {
        Message echo = new Message();
        echo.setType(MessageType.MESSAGE);
        echo.setFrom("alice");
        echo.setTo("bob");
        echo.setText("hi");
        echo.setTimestamp(FIXED_MS);

        controller.onMessage(echo);

        assertThat(model.getHistory("bob")).isEmpty();
        assertThat(view.incoming).isEmpty();
    }

    @Test
    void onMessage_appendsIncoming_andNotifiesView() {
        Message msg = new Message();
        msg.setType(MessageType.MESSAGE);
        msg.setFrom("bob");
        msg.setTo("alice");
        msg.setText("hello");
        msg.setTimestamp(42L);

        controller.onMessage(msg);

        ChatMessage stored = model.getHistory("bob").get(0);
        assertThat(stored.getSender()).isEqualTo("bob");
        assertThat(stored.getText()).isEqualTo("hello");
        assertThat(stored.getTimestamp()).isEqualTo(42L);
        assertThat(view.incoming).containsExactly("bob:hello");
    }

    @Test
    void onMessage_substitutesClockTimestamp_whenMissing() {
        Message msg = new Message();
        msg.setType(MessageType.MESSAGE);
        msg.setFrom("bob");
        msg.setTo("alice");
        msg.setText("ping");

        controller.onMessage(msg);

        assertThat(model.getHistory("bob").get(0).getTimestamp()).isEqualTo(FIXED_MS);
    }

    @Test
    void onMessage_ignoresPartialFrames() {
        Message m1 = new Message(); m1.setType(MessageType.MESSAGE); m1.setFrom("bob");                 // no to/text
        Message m2 = new Message(); m2.setType(MessageType.MESSAGE); m2.setTo("alice"); m2.setText("x"); // no from

        controller.onMessage(m1);
        controller.onMessage(m2);

        assertThat(view.incoming).isEmpty();
    }

    @Test
    void onUserStatus_updatesModel_andNotifiesView() {
        controller.onUserStatus("bob", false);

        assertThat(model.getContact("bob").isOnline()).isFalse();
        assertThat(view.statusChanges).containsExactly("bob");
    }

    @Test
    void onServerError_andOnDisconnected_propagateToView() {
        controller.onServerError("boom");
        controller.onDisconnected("link down");

        assertThat(view.errors).containsExactly("boom");
        assertThat(view.disconnectReason).isEqualTo("link down");
    }

    /* ---- doubles ---- */

    private static final class FakeMessenger implements Messenger {
        private final String username;
        final List<Message> sentFrames = new ArrayList<>();
        ConnectionListener subscribedListener;

        FakeMessenger(String username) { this.username = username; }
        @Override public void connect(String host, int port, int timeoutMs) throws IOException { }
        @Override public Message login(String u, String p) { return null; }
        @Override public void startReader(ConnectionListener listener) { this.subscribedListener = listener; }
        @Override public void send(Message msg) { sentFrames.add(msg); }
        @Override public String getUsername() { return username; }
        @Override public void close() { }
    }

    private static final class RecordingView implements ChatView {
        final List<String> outgoing = new ArrayList<>();
        final List<String> incoming = new ArrayList<>();
        final List<String> statusChanges = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        String disconnectReason;

        @Override public void onOutgoingAppended(String peer, ChatMessage m) { outgoing.add(peer + ":" + m.getText()); }
        @Override public void onIncomingAppended(String peer, ChatMessage m) { incoming.add(peer + ":" + m.getText()); }
        @Override public void onContactStatusChanged(String username) { statusChanges.add(username); }
        @Override public void onServerError(String text) { errors.add(text); }
        @Override public void onDisconnected(String reason) { disconnectReason = reason; }
    }
}
