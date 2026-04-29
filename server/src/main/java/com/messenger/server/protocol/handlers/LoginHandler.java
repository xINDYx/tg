package com.messenger.server.protocol.handlers;

import com.messenger.server.dto.Message;
import com.messenger.server.dto.MessageType;
import com.messenger.server.protocol.MessageHandler;
import com.messenger.server.service.AuthService;
import com.messenger.server.service.SessionRegistry;
import com.messenger.server.transport.ClientChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Authenticates one channel and seeds the client with the current roster.
 * If the user already had a live session, the previous one is force-closed
 * (single-session-per-user policy).
 */
public final class LoginHandler implements MessageHandler {

    private static final Logger log = LoggerFactory.getLogger(LoginHandler.class);

    private final AuthService authService;
    private final SessionRegistry registry;

    public LoginHandler(AuthService authService, SessionRegistry registry) {
        this.authService = authService;
        this.registry = registry;
    }

    @Override public String type() { return MessageType.LOGIN; }
    @Override public boolean requiresAuthentication() { return false; }

    @Override
    public void handle(Message msg, ClientChannel channel) {
        if (channel.username() != null) {
            channel.send(Message.error("Already authenticated"));
            return;
        }
        String username = msg.getUsername();
        String password = msg.getPassword();
        if (!authService.authenticate(username, password)) {
            channel.send(Message.loginResult(false, username, "Invalid username or password", null));
            return;
        }
        registry.register(username, channel).ifPresent(prev -> {
            log.info("Replacing existing session for '{}'", username);
            prev.send(Message.error("Signed in from another location"));
            prev.disconnect();
        });
        channel.bindUsername(username);
        channel.send(Message.loginResult(true, username, null, registry.roster()));
        log.info("User '{}' authenticated", username);
    }
}
