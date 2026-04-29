package com.messenger.server.dto;

public final class MessageType {
    private MessageType() {}

    public static final String LOGIN        = "LOGIN";
    public static final String LOGIN_RESULT = "LOGIN_RESULT";
    public static final String MESSAGE      = "MESSAGE";
    public static final String USER_LIST    = "USER_LIST";
    public static final String USER_STATUS  = "USER_STATUS";
    public static final String ERROR        = "ERROR";
}
