package com.messenger.client.network;

import com.messenger.client.protocol.Message;
import com.messenger.client.protocol.MessageType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MessageRouterTest {

    private MessageRouter router;
    private RecordingListener listener;

    @BeforeEach
    void setUp() {
        router = MessageRouter.defaultRouter();
        listener = new RecordingListener();
    }

    @Test
    void routesChatMessage_toOnMessage() {
        Message msg = new Message();
        msg.setType(MessageType.MESSAGE);
        msg.setFrom("bob");
        msg.setText("hi");

        router.route(msg, listener);

        assertThat(listener.messages).singleElement()
                .satisfies(m -> {
                    assertThat(m.getFrom()).isEqualTo("bob");
                    assertThat(m.getText()).isEqualTo("hi");
                });
    }

    @Test
    void routesUserStatus_unwrappingOnlineFlag() {
        Message msg = new Message();
        msg.setType(MessageType.USER_STATUS);
        msg.setUsername("bob");
        msg.setOnline(true);

        router.route(msg, listener);

        assertThat(listener.statuses).containsExactly("bob:true");
    }

    @Test
    void userStatus_treatsNullOnlineAsFalse() {
        Message msg = new Message();
        msg.setType(MessageType.USER_STATUS);
        msg.setUsername("bob");
        // online intentionally left null

        router.route(msg, listener);

        assertThat(listener.statuses).containsExactly("bob:false");
    }

    @Test
    void routesError_toOnServerError() {
        Message msg = new Message();
        msg.setType(MessageType.ERROR);
        msg.setText("boom");

        router.route(msg, listener);

        assertThat(listener.errors).containsExactly("boom");
    }

    @Test
    void unknownTypeIsSilentlyIgnored_forForwardCompatibility() {
        Message msg = new Message();
        msg.setType("FUTURE_TYPE");

        router.route(msg, listener);

        assertThat(listener.messages).isEmpty();
        assertThat(listener.statuses).isEmpty();
        assertThat(listener.errors).isEmpty();
    }

    @Test
    void nullInputsAreNoops() {
        router.route(null, listener);
        router.route(new Message(), listener); // type==null

        assertThat(listener.messages).isEmpty();
    }

    @Test
    void customHandlerCanBeRegistered_withoutEditingRouter() {
        List<Message> seen = new ArrayList<>();
        MessageRouter custom = new MessageRouter(List.of(
                new IncomingMessageHandler() {
                    @Override public String type() { return "CUSTOM"; }
                    @Override public void handle(Message m, ConnectionListener l) { seen.add(m); }
                }
        ));
        Message msg = new Message();
        msg.setType("CUSTOM");

        custom.route(msg, listener);

        assertThat(seen).hasSize(1);
    }

    private static final class RecordingListener implements ConnectionListener {
        final List<Message> messages = new ArrayList<>();
        final List<String> statuses = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        String disconnectReason;

        @Override public void onMessage(Message message) { messages.add(message); }
        @Override public void onUserStatus(String username, boolean online) { statuses.add(username + ":" + online); }
        @Override public void onServerError(String text) { errors.add(text); }
        @Override public void onDisconnected(String reason) { disconnectReason = reason; }
    }
}
