package com.messenger.client.network;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messenger.client.protocol.Message;
import com.messenger.client.protocol.MessageType;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * TCP-based {@link Messenger} implementation.
 *
 * <p>Login is performed synchronously (request/response) so the login screen
 * can show errors inline. After {@link #login} returns successfully, the
 * caller starts {@link #startReader} and begins receiving asynchronous
 * notifications via {@link ConnectionListener}.
 */
public final class ServerConnection implements Messenger {

    private final ObjectMapper mapper = new ObjectMapper();
    private final MessageRouter router;

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private final Object writeLock = new Object();
    private volatile boolean readerRunning;
    private Thread readerThread;
    private ConnectionListener listener;

    private String username;

    public ServerConnection() {
        this(MessageRouter.defaultRouter());
    }

    public ServerConnection(MessageRouter router) {
        this.router = router;
    }

    @Override
    public void connect(String host, int port, int timeoutMs) throws IOException {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), timeoutMs);
        s.setKeepAlive(true);
        this.socket = s;
        this.reader = new BufferedReader(
                new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        this.writer = new PrintWriter(
                new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), false);
    }

    @Override
    public Message login(String username, String password) throws IOException {
        sendRaw(Message.login(username, password));
        String line = reader.readLine();
        if (line == null) {
            throw new IOException("Server closed connection during login");
        }
        Message reply = mapper.readValue(line, Message.class);
        if (MessageType.LOGIN_RESULT.equals(reply.getType()) && Boolean.TRUE.equals(reply.getSuccess())) {
            this.username = username;
        }
        return reply;
    }

    @Override
    public void startReader(ConnectionListener listener) {
        if (readerRunning) {
            throw new IllegalStateException("Reader already running");
        }
        this.listener = listener;
        this.readerRunning = true;
        Thread t = new Thread(this::readLoop, "server-reader");
        t.setDaemon(true);
        t.start();
        this.readerThread = t;
    }

    @Override
    public void send(Message msg) {
        try {
            sendRaw(msg);
        } catch (IOException e) {
            stopReader("send failed: " + e.getMessage());
        }
    }

    private void sendRaw(Message msg) throws IOException {
        String json = mapper.writeValueAsString(msg);
        synchronized (writeLock) {
            writer.print(json);
            writer.print('\n');
            writer.flush();
            if (writer.checkError()) {
                throw new IOException("Write failed");
            }
        }
    }

    private void readLoop() {
        try {
            String line;
            while (readerRunning && (line = reader.readLine()) != null) {
                Message msg = mapper.readValue(line, Message.class);
                router.route(msg, listener);
            }
            stopReader("Server closed connection");
        } catch (IOException e) {
            stopReader(e.getMessage());
        } catch (Exception e) {
            stopReader("Protocol error: " + e.getMessage());
        }
    }

    private void stopReader(String reason) {
        if (!readerRunning) return;
        readerRunning = false;
        ConnectionListener l = listener;
        if (l != null) l.onDisconnected(reason != null ? reason : "Disconnected");
        close();
    }

    @Override
    public void close() {
        try { if (socket != null && !socket.isClosed()) socket.close(); } catch (IOException ignored) {}
    }

    @Override
    public String getUsername() { return username; }
}
