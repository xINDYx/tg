package com.messenger.client.protocol;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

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

    public static Message login(String username, String password) {
        Message m = new Message();
        m.type = MessageType.LOGIN;
        m.username = username;
        m.password = password;
        return m;
    }

    public static Message send(String to, String text) {
        Message m = new Message();
        m.type = MessageType.MESSAGE;
        m.to = to;
        m.text = text;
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
