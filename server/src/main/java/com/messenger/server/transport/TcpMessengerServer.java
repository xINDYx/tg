package com.messenger.server.transport;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messenger.server.protocol.MessageDispatcher;
import com.messenger.server.service.SessionRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Owns the {@link ServerSocket} accept loop. Each accepted connection is
 * handed to a {@link ClientSession} running on a daemon thread from a cached
 * pool — appropriate for an MVP with a small bounded number of clients.
 */
public final class TcpMessengerServer implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(TcpMessengerServer.class);

    private final int port;
    private final MessageDispatcher dispatcher;
    private final SessionRegistry registry;
    private final ObjectMapper mapper;
    private final ExecutorService workers;

    private ServerSocket serverSocket;

    public TcpMessengerServer(int port,
                              MessageDispatcher dispatcher,
                              SessionRegistry registry,
                              ObjectMapper mapper) {
        this.port = port;
        this.dispatcher = dispatcher;
        this.registry = registry;
        this.mapper = mapper;
        this.workers = Executors.newCachedThreadPool(daemonThreads("messenger-client"));
    }

    public void start() throws IOException {
        this.serverSocket = new ServerSocket(port);
        log.info("Messenger TCP server listening on 0.0.0.0:{}", port);
        try {
            while (!serverSocket.isClosed()) {
                Socket client = serverSocket.accept();
                workers.execute(new ClientSession(client, dispatcher, registry, mapper));
            }
        } catch (IOException e) {
            if (!serverSocket.isClosed()) {
                log.error("accept() loop terminated unexpectedly", e);
                throw e;
            }
        }
    }

    @Override
    public void close() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        workers.shutdownNow();
    }

    private static ThreadFactory daemonThreads(String prefix) {
        AtomicLong counter = new AtomicLong(1);
        return r -> {
            Thread t = new Thread(r, prefix + "-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
    }
}
