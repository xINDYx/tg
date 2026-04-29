package com.messenger.server.transport;

import com.messenger.server.dto.Message;

/**
 * Outbound side of one client connection. Handlers and the
 * {@link com.messenger.server.service.SessionRegistry} talk to clients through
 * this interface, never to the concrete {@link ClientSession}, so the domain
 * stays decoupled from the TCP transport (and is trivially mockable in tests).
 */
public interface ClientChannel {

    /**
     * Identifier of the authenticated user, or {@code null} for sessions that
     * have not yet completed login.
     */
    String username();

    /** Bind this channel to an authenticated username. */
    void bindUsername(String username);

    /** Asynchronously enqueues {@code msg} for delivery; never throws. */
    void send(Message msg);

    /** Force-closes the underlying transport. */
    void disconnect();
}
