package com.messenger.server.protocol.handlers;

import com.messenger.server.dto.Message;
import com.messenger.server.dto.MessageType;
import com.messenger.server.protocol.MessageHandler;
import com.messenger.server.service.SessionRegistry;
import com.messenger.server.transport.ClientChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;

/**
 * Routes one personal text message to the recipient if they are online and
 * echoes a server-stamped copy back to the sender so the sender's UI can
 * display the canonical timestamp. Offline recipients are silently dropped —
 * MVP per ТЗ does not persist messages.
 */
public final class SendMessageHandler implements MessageHandler {

    private static final Logger log = LoggerFactory.getLogger(SendMessageHandler.class);

    private final SessionRegistry registry;
    private final Clock clock;

    public SendMessageHandler(SessionRegistry registry, Clock clock) {
        this.registry = registry;
        this.clock = clock;
    }

    @Override public String type() { return MessageType.MESSAGE; }
    @Override public boolean requiresAuthentication() { return true; }

    @Override
    public void handle(Message msg, ClientChannel channel) {
        if (msg.getTo() == null || msg.getTo().isBlank()
                || msg.getText() == null || msg.getText().isEmpty()) {
            channel.send(Message.error("Message must contain 'to' and non-empty 'text'"));
            return;
        }
        Message out = Message.chat(channel.username(), msg.getTo(), msg.getText(), clock.millis());
        registry.findByUsername(msg.getTo())
                .ifPresentOrElse(dest -> dest.send(out),
                        () -> log.debug("Recipient '{}' is offline; dropping (no MVP persistence)", msg.getTo()));
        channel.send(out);
    }
}
