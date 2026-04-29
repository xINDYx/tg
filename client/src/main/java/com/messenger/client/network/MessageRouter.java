package com.messenger.client.network;

import com.messenger.client.protocol.Message;
import com.messenger.client.protocol.MessageType;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Routes server-pushed frames to {@link IncomingMessageHandler}s by type.
 * The dispatch {@code switch} that previously lived inline in
 * {@link ServerConnection} is replaced by a registry — handlers can be added
 * or replaced without editing the router (Open/Closed Principle).
 */
public final class MessageRouter {

    private final Map<String, IncomingMessageHandler> handlers = new HashMap<>();

    public MessageRouter(Collection<IncomingMessageHandler> handlers) {
        for (IncomingMessageHandler h : handlers) {
            this.handlers.put(h.type(), h);
        }
    }

    /** Default router wired with every server-initiated frame type. */
    public static MessageRouter defaultRouter() {
        return new MessageRouter(List.of(
                new ChatMessageHandler(),
                new UserStatusHandler(),
                new ServerErrorHandler()
        ));
    }

    public void route(Message message, ConnectionListener listener) {
        if (message == null || message.getType() == null || listener == null) return;
        IncomingMessageHandler handler = handlers.get(message.getType());
        if (handler != null) handler.handle(message, listener);
        // unknown server-initiated types are silently ignored — forward-compat
    }

    /* -- Built-in handlers (Command pattern) -- */

    private static final class ChatMessageHandler implements IncomingMessageHandler {
        @Override public String type() { return MessageType.MESSAGE; }
        @Override public void handle(Message m, ConnectionListener l) { l.onMessage(m); }
    }

    private static final class UserStatusHandler implements IncomingMessageHandler {
        @Override public String type() { return MessageType.USER_STATUS; }
        @Override public void handle(Message m, ConnectionListener l) {
            l.onUserStatus(m.getUsername(), Boolean.TRUE.equals(m.getOnline()));
        }
    }

    private static final class ServerErrorHandler implements IncomingMessageHandler {
        @Override public String type() { return MessageType.ERROR; }
        @Override public void handle(Message m, ConnectionListener l) { l.onServerError(m.getText()); }
    }
}
