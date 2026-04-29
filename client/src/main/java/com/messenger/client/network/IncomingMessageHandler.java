package com.messenger.client.network;

import com.messenger.client.protocol.Message;

/**
 * GoF Command — encapsulates one client-side reaction to a server-pushed
 * frame type. Wired into {@link MessageRouter} at startup; new frame types
 * are added by registering a new handler, not by editing a switch.
 */
public interface IncomingMessageHandler {

    /** The {@link com.messenger.client.protocol.MessageType} this handler reacts to. */
    String type();

    /** Forward the decoded {@code message} to the supplied {@code listener}. */
    void handle(Message message, ConnectionListener listener);
}
