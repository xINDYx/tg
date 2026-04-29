package com.messenger.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory client-side state. Per ТЗ, the server does not persist messages;
 * each client keeps its own session-local history.
 *
 * Not thread-safe — all mutation happens on the EDT.
 */
public final class ChatModel {

    private final String selfUsername;
    private final Map<String, Contact> contacts = new LinkedHashMap<>();
    private final Map<String, List<ChatMessage>> history = new HashMap<>();

    public ChatModel(String selfUsername) {
        this.selfUsername = selfUsername;
    }

    public String getSelfUsername() { return selfUsername; }

    public List<Contact> getContacts() {
        return new ArrayList<>(contacts.values());
    }

    public Contact getContact(String username) {
        return contacts.get(username);
    }

    public void setContacts(List<Contact> initial) {
        contacts.clear();
        for (Contact c : initial) {
            if (c.getUsername().equals(selfUsername)) continue;
            contacts.put(c.getUsername(), c);
        }
    }

    public void setOnline(String username, boolean online) {
        Contact c = contacts.get(username);
        if (c != null) {
            c.setOnline(online);
        } else if (!username.equals(selfUsername)) {
            contacts.put(username, new Contact(username, online));
        }
    }

    public List<ChatMessage> getHistory(String peer) {
        List<ChatMessage> list = history.get(peer);
        return list != null ? Collections.unmodifiableList(list) : Collections.emptyList();
    }

    /**
     * Records a message in the conversation with {@code peer} (the other participant —
     * either the sender, if it was inbound, or the recipient, for our own outgoing copy).
     */
    public void appendMessage(String peer, ChatMessage message) {
        history.computeIfAbsent(peer, k -> new ArrayList<>()).add(message);
    }
}
