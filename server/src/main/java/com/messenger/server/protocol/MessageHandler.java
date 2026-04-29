package com.messenger.server.protocol;

import com.messenger.server.dto.Message;
import com.messenger.server.transport.ClientChannel;

/**
 * GoF Command — encapsulates the server-side action triggered by one
 * {@link com.messenger.server.dto.MessageType inbound message type}. New
 * message types are added by registering a new handler with
 * {@link MessageDispatcher}, never by editing a switch.
 */
public interface MessageHandler {

    /** The {@link com.messenger.server.dto.MessageType} this handler reacts to. */
    String type();

    /**
     * Whether the channel must already be authenticated. When this returns
     * {@code true} and the channel is anonymous, the dispatcher rejects the
     * frame with {@code ERROR "Login required"} before invoking
     * {@link #handle}.
     */
    boolean requiresAuthentication();

    /**
     * Process one decoded inbound frame for {@code channel}. Implementations
     * should not throw — protocol errors must be reported as {@code ERROR}
     * frames sent through {@code channel}.
     */
    void handle(Message message, ClientChannel channel);
}
