package com.messenger.client.network;

import com.messenger.client.protocol.Message;

import java.io.IOException;

/**
 * Facade between the UI and the underlying TCP transport. The view layer
 * depends on this interface only — never on {@link ServerConnection} — so the
 * messenger can be swapped (or stubbed in tests) without touching Swing code.
 */
public interface Messenger {

    /** Opens the TCP connection. Throws on network failure. */
    void connect(String host, int port, int timeoutMs) throws IOException;

    /**
     * Sends LOGIN, blocks until the server replies. Returns the parsed
     * response — caller checks {@code success}.
     */
    Message login(String username, String password) throws IOException;

    /**
     * Starts the asynchronous reader. Subsequent server-pushed frames fire
     * via {@code listener}; callbacks run on the reader thread.
     */
    void startReader(ConnectionListener listener);

    /** Sends a frame on the wire. Silently disconnects on I/O failure. */
    void send(Message msg);

    /** Username this connection is authenticated as, or {@code null}. */
    String getUsername();

    /** Closes the underlying socket; safe to call repeatedly. */
    void close();
}
