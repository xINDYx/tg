package com.messenger.server.protocol.handlers;

import com.messenger.server.dto.Message;
import com.messenger.server.dto.MessageType;
import com.messenger.server.repository.InMemoryUserRepository;
import com.messenger.server.security.PasswordHasher;
import com.messenger.server.service.AuthService;
import com.messenger.server.service.SessionRegistry;
import com.messenger.server.transport.RecordingChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginHandlerTest {

    private static final PasswordHasher PLAIN = String::equals;

    private InMemoryUserRepository users;
    private SessionRegistry registry;
    private LoginHandler handler;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository().put("alice", "secret").put("bob", "secret");
        registry = new SessionRegistry(users);
        handler = new LoginHandler(new AuthService(users, PLAIN), registry);
    }

    @Test
    void handler_advertisesLoginType_andDoesNotRequireAuth() {
        assertThat(handler.type()).isEqualTo(MessageType.LOGIN);
        assertThat(handler.requiresAuthentication()).isFalse();
    }

    @Test
    void successfulLogin_bindsUsername_andSendsRoster() {
        RecordingChannel ch = new RecordingChannel();

        handler.handle(login("alice", "secret"), ch);

        assertThat(ch.username()).isEqualTo("alice");
        Message reply = ch.lastSent();
        assertThat(reply.getType()).isEqualTo(MessageType.LOGIN_RESULT);
        assertThat(reply.getSuccess()).isTrue();
        assertThat(reply.getUsername()).isEqualTo("alice");
        assertThat(reply.getUsers()).extracting(u -> u.getUsername())
                .containsExactly("alice", "bob");
        assertThat(registry.findByUsername("alice")).containsSame(ch);
    }

    @Test
    void wrongPassword_emitsFailureFrame_andDoesNotBind() {
        RecordingChannel ch = new RecordingChannel();

        handler.handle(login("alice", "wrong"), ch);

        assertThat(ch.username()).isNull();
        Message reply = ch.lastSent();
        assertThat(reply.getType()).isEqualTo(MessageType.LOGIN_RESULT);
        assertThat(reply.getSuccess()).isFalse();
        assertThat(reply.getText()).contains("Invalid");
        assertThat(registry.findByUsername("alice")).isEmpty();
    }

    @Test
    void duplicateLogin_disconnectsPreviousSession_andReplacesIt() {
        RecordingChannel first = new RecordingChannel();
        handler.handle(login("alice", "secret"), first);

        RecordingChannel second = new RecordingChannel();
        handler.handle(login("alice", "secret"), second);

        assertThat(first.disconnected()).isTrue();
        assertThat(first.sent()).anyMatch(m -> MessageType.ERROR.equals(m.getType())
                && m.getText() != null && m.getText().contains("another location"));
        assertThat(registry.findByUsername("alice")).containsSame(second);
    }

    @Test
    void alreadyAuthenticated_repliesError() {
        RecordingChannel ch = new RecordingChannel("alice");

        handler.handle(login("alice", "secret"), ch);

        assertThat(ch.lastSent().getType()).isEqualTo(MessageType.ERROR);
        assertThat(ch.lastSent().getText()).isEqualTo("Already authenticated");
    }

    private static Message login(String u, String p) {
        Message m = new Message();
        m.setType(MessageType.LOGIN);
        m.setUsername(u);
        m.setPassword(p);
        return m;
    }
}
