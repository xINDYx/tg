package com.messenger.server.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Wire-protocol envelope. Single flat DTO with optional fields keeps JSON
 * parsing trivial and the protocol self-describing.
 *
 * <p>Field usage by {@link MessageType}:
 * <ul>
 *   <li>{@code LOGIN}        — username, password</li>
 *   <li>{@code LOGIN_RESULT} — success, username, text (error on failure), users (initial roster)</li>
 *   <li>{@code MESSAGE}      — from, to, text, timestamp</li>
 *   <li>{@code USER_LIST}    — users</li>
 *   <li>{@code USER_STATUS}  — username, online</li>
 *   <li>{@code ERROR}        — text</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class Message {

    private String type;

    private String username;
    private String password;

    private String from;
    private String to;
    private String text;
    private Long timestamp;

    private Boolean success;
    private Boolean online;

    private List<UserInfo> users;

    public Message() {}

    public static Message loginResult(boolean success, String username, String error, List<UserInfo> users) {
        Message m = new Message();
        m.type = MessageType.LOGIN_RESULT;
        m.success = success;
        m.username = username;
        m.text = error;
        m.users = users;
        return m;
    }

    public static Message userList(List<UserInfo> users) {
        Message m = new Message();
        m.type = MessageType.USER_LIST;
        m.users = users;
        return m;
    }

    public static Message userStatus(String username, boolean online) {
        Message m = new Message();
        m.type = MessageType.USER_STATUS;
        m.username = username;
        m.online = online;
        return m;
    }

    public static Message error(String text) {
        Message m = new Message();
        m.type = MessageType.ERROR;
        m.text = text;
        return m;
    }

    public static Message chat(String from, String to, String text, long timestamp) {
        Message m = new Message();
        m.type = MessageType.MESSAGE;
        m.from = from;
        m.to = to;
        m.text = text;
        m.timestamp = timestamp;
        return m;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFrom() { return from; }
    public void setFrom(String from) { this.from = from; }

    public String getTo() { return to; }
    public void setTo(String to) { this.to = to; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public Long getTimestamp() { return timestamp; }
    public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }

    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }

    public Boolean getOnline() { return online; }
    public void setOnline(Boolean online) { this.online = online; }

    public List<UserInfo> getUsers() { return users; }
    public void setUsers(List<UserInfo> users) { this.users = users; }
}
