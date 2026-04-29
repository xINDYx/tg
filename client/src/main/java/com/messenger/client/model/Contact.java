package com.messenger.client.model;

public final class Contact {

    private final String username;
    private boolean online;

    public Contact(String username, boolean online) {
        this.username = username;
        this.online = online;
    }

    public String getUsername() { return username; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
