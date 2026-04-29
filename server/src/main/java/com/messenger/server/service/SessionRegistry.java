package com.messenger.server.service;

import com.messenger.server.dto.Message;
import com.messenger.server.dto.UserInfo;
import com.messenger.server.repository.UserRepository;
import com.messenger.server.transport.ClientChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Tracks live client sessions and broadcasts presence changes.
 *
 * <p>Routing is intentionally pulled out of this class: it merely answers
 * "who is online?" and "fan out this presence event". The transport layer
 * uses {@link #findByUsername(String)} to deliver chat messages. Sessions are
 * referenced through the {@link ClientChannel} interface, not the concrete
 * transport class — keeps this service unit-testable.
 *
 * <p>Thread-safe: every public method may be called from any client thread.
 */
public final class SessionRegistry {

    private final UserRepository users;
    private final ConcurrentMap<String, ClientChannel> sessions = new ConcurrentHashMap<>();

    public SessionRegistry(UserRepository users) {
        this.users = users;
    }

    /**
     * Binds a session to a username. If the user already had a live session
     * the previous one is returned so the caller can disconnect it
     * (single-session-per-user policy).
     */
    public Optional<ClientChannel> register(String username, ClientChannel session) {
        ClientChannel previous = sessions.put(username, session);
        broadcastStatus(username, true, session);
        return Optional.ofNullable(previous);
    }

    /** Removes the session only if it still owns the slot, then broadcasts offline. */
    public void unregister(String username, ClientChannel session) {
        if (sessions.remove(username, session)) {
            broadcastStatus(username, false, null);
        }
    }

    public Optional<ClientChannel> findByUsername(String username) {
        return Optional.ofNullable(sessions.get(username));
    }

    /**
     * Snapshot of every known user with a live-online flag — used to seed the
     * sidebar on a freshly-authenticated client.
     */
    public List<UserInfo> roster() {
        List<String> all = users.findAllUsernames();
        List<UserInfo> out = new ArrayList<>(all.size());
        for (String u : all) {
            out.add(new UserInfo(u, sessions.containsKey(u)));
        }
        return out;
    }

    private void broadcastStatus(String username, boolean online, ClientChannel except) {
        Message status = Message.userStatus(username, online);
        for (ClientChannel s : sessions.values()) {
            if (s == except) continue;
            s.send(status);
        }
    }
}
