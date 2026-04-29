package com.messenger.client.network;

import com.messenger.client.protocol.Message;

/**
 * Callbacks fire on the network reader thread; UI consumers must
 * marshal to the EDT themselves (e.g. {@code SwingUtilities.invokeLater}).
 */
public interface ConnectionListener {

    void onMessage(Message message);

    void onUserStatus(String username, boolean online);

    void onServerError(String text);

    void onDisconnected(String reason);
}
