package com.messenger.server.transport;

import com.messenger.server.dto.Message;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double of {@link ClientChannel}. Captures every outbound frame and
 * records whether {@link #disconnect()} was called.
 */
public final class RecordingChannel implements ClientChannel {

    private final List<Message> sent = new ArrayList<>();
    private String username;
    private boolean disconnected;

    public RecordingChannel() {}

    public RecordingChannel(String username) {
        this.username = username;
    }

    @Override public String username() { return username; }

    @Override public void bindUsername(String username) { this.username = username; }

    @Override public void send(Message msg) { sent.add(msg); }

    @Override public void disconnect() { disconnected = true; }

    public List<Message> sent() { return sent; }

    public Message lastSent() {
        if (sent.isEmpty()) throw new IllegalStateException("No messages sent");
        return sent.get(sent.size() - 1);
    }

    public boolean disconnected() { return disconnected; }
}
