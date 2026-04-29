package com.messenger.client.controller;

import com.messenger.client.model.ChatMessage;
import com.messenger.client.model.ChatModel;
import com.messenger.client.network.ConnectionListener;
import com.messenger.client.network.Messenger;
import com.messenger.client.protocol.Message;

import java.time.Clock;
import java.util.Objects;

/**
 * Presenter (MVP) — sits between {@link Messenger} (network) and the View.
 * Owns the {@link ChatModel}, applies inbound frames, builds outbound frames
 * and forwards UI-relevant changes to a {@link ChatView}.
 *
 * <p>Pulled out of MainFrame so the view layer becomes pure rendering and the
 * controller can be unit-tested without Swing.
 */
public final class ChatController implements ConnectionListener {

    private final Messenger messenger;
    private final ChatModel model;
    private final ChatView view;
    private final Clock clock;

    public ChatController(Messenger messenger, ChatModel model, ChatView view) {
        this(messenger, model, view, Clock.systemDefaultZone());
    }

    public ChatController(Messenger messenger, ChatModel model, ChatView view, Clock clock) {
        this.messenger = Objects.requireNonNull(messenger);
        this.model = Objects.requireNonNull(model);
        this.view = Objects.requireNonNull(view);
        this.clock = Objects.requireNonNull(clock);
    }

    public ChatModel model() { return model; }

    /** Subscribes to network events; call after the view is constructed. */
    public void start() {
        messenger.startReader(this);
    }

    /**
     * Builds a chat envelope, optimistically appends to local history and
     * pushes it on the wire.
     */
    public void sendMessage(String to, String text) {
        if (to == null || to.isBlank() || text == null || text.isEmpty()) return;
        ChatMessage local = new ChatMessage(model.getSelfUsername(), text, clock.millis());
        model.appendMessage(to, local);
        view.onOutgoingAppended(to, local);
        messenger.send(Message.send(to, text));
    }

    /* ---- ConnectionListener ---- */

    @Override
    public void onMessage(Message message) {
        String self = model.getSelfUsername();
        String from = message.getFrom();
        String to = message.getTo();
        if (from == null || to == null || message.getText() == null) return;
        // Server echoes our outbound frames so it can stamp them; the optimistic
        // local copy already in history would otherwise be duplicated.
        if (from.equals(self)) return;

        long ts = message.getTimestamp() != null ? message.getTimestamp() : clock.millis();
        ChatMessage cm = new ChatMessage(from, message.getText(), ts);
        model.appendMessage(from, cm);
        view.onIncomingAppended(from, cm);
    }

    @Override
    public void onUserStatus(String username, boolean online) {
        model.setOnline(username, online);
        view.onContactStatusChanged(username);
    }

    @Override
    public void onServerError(String text) {
        view.onServerError(text);
    }

    @Override
    public void onDisconnected(String reason) {
        view.onDisconnected(reason);
    }
}
