package com.messenger.server.protocol;

import com.messenger.server.dto.Message;
import com.messenger.server.transport.ClientChannel;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Routes one decoded {@link Message} to the {@link MessageHandler} registered
 * for its type. The previously hand-written {@code switch} is replaced by a
 * {@code Map} so adding a message type is a closed-for-modification change
 * (Open/Closed Principle).
 */
public final class MessageDispatcher {

    private final Map<String, MessageHandler> handlers = new HashMap<>();

    public MessageDispatcher(Collection<MessageHandler> handlers) {
        for (MessageHandler h : handlers) {
            MessageHandler previous = this.handlers.put(h.type(), h);
            if (previous != null) {
                throw new IllegalStateException(
                        "Two handlers registered for type '" + h.type() + "': "
                                + previous.getClass() + " and " + h.getClass());
            }
        }
    }

    /**
     * Dispatches one frame. Pre-validates {@code type} presence and
     * authentication state so handlers can stay focused on protocol logic.
     */
    public void dispatch(Message message, ClientChannel channel) {
        String type = message.getType();
        if (type == null) {
            channel.send(Message.error("Missing 'type'"));
            return;
        }
        MessageHandler handler = handlers.get(type);
        if (handler == null) {
            channel.send(Message.error(
                    channel.username() == null ? "Login required" : "Unknown type: " + type));
            return;
        }
        if (handler.requiresAuthentication() && channel.username() == null) {
            channel.send(Message.error("Login required"));
            return;
        }
        handler.handle(message, channel);
    }
}
