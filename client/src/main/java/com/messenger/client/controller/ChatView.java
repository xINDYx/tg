package com.messenger.client.controller;

import com.messenger.client.model.ChatMessage;

/**
 * Callback surface the {@link ChatController} drives. Concrete view (Swing
 * {@code MainFrame}) implements this interface and is responsible for
 * marshalling onto the EDT — controller is thread-agnostic.
 */
public interface ChatView {

    /** Our own outbound message has been added to the conversation with {@code peer}. */
    void onOutgoingAppended(String peer, ChatMessage message);

    /** A new message arrived from {@code peer}. */
    void onIncomingAppended(String peer, ChatMessage message);

    /** Online/offline state of {@code username} changed. */
    void onContactStatusChanged(String username);

    /** Server pushed a non-fatal {@code ERROR} frame. */
    void onServerError(String text);

    /** Connection was lost; view should notify the user and exit. */
    void onDisconnected(String reason);
}
