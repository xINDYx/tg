package com.messenger.server.transport;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.messenger.server.dto.Message;
import com.messenger.server.protocol.MessageDispatcher;
import com.messenger.server.service.SessionRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Owns one TCP socket: reads line-delimited JSON, hands every decoded frame
 * to the {@link MessageDispatcher}, writes responses through a synchronized
 * writer. All protocol decisions live in handlers — this class is pure
 * transport.
 */
public final class ClientSession implements Runnable, ClientChannel {

    private static final Logger log = LoggerFactory.getLogger(ClientSession.class);

    private final Socket socket;
    private final MessageDispatcher dispatcher;
    private final SessionRegistry registry;
    private final ObjectMapper mapper;

    private final Object writeLock = new Object();
    private PrintWriter writer;
    private volatile String username;

    public ClientSession(Socket socket,
                         MessageDispatcher dispatcher,
                         SessionRegistry registry,
                         ObjectMapper mapper) {
        this.socket = socket;
        this.dispatcher = dispatcher;
        this.registry = registry;
        this.mapper = mapper;
    }

    @Override
    public void run() {
        String remote = socket.getRemoteSocketAddress().toString();
        log.info("Client connected: {}", remote);

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter w = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), false)) {

            this.writer = w;

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                try {
                    dispatcher.dispatch(mapper.readValue(line, Message.class), this);
                } catch (JsonProcessingException e) {
                    log.warn("Malformed frame from {}: {}", remote, e.getOriginalMessage());
                    send(Message.error("Malformed message"));
                } catch (RuntimeException e) {
                    log.error("Error handling frame from {} (user={})", remote, username, e);
                    send(Message.error("Internal server error"));
                }
            }
        } catch (IOException e) {
            log.info("Client {} dropped: {}", remote, e.getMessage());
        } finally {
            cleanup(remote);
        }
    }

    /* ---- ClientChannel ---- */

    @Override public String username() { return username; }

    @Override
    public void bindUsername(String username) {
        this.username = username;
    }

    @Override
    public void send(Message msg) {
        PrintWriter w = this.writer;
        if (w == null) return;
        try {
            String json = mapper.writeValueAsString(msg);
            synchronized (writeLock) {
                w.print(json);
                w.print('\n');
                w.flush();
            }
        } catch (JsonProcessingException e) {
            log.error("Could not serialize outgoing message", e);
        }
    }

    @Override
    public void disconnect() {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    private void cleanup(String remote) {
        if (username != null) {
            registry.unregister(username, this);
            log.info("User '{}' disconnected ({})", username, remote);
        } else {
            log.info("Client {} disconnected (unauthenticated)", remote);
        }
        try {
            if (!socket.isClosed()) socket.close();
        } catch (IOException ignored) {
        }
    }
}
