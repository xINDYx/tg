package com.messenger.server.service;

import com.messenger.server.dto.Message;
import com.messenger.server.dto.MessageType;
import com.messenger.server.dto.UserInfo;
import com.messenger.server.repository.InMemoryUserRepository;
import com.messenger.server.transport.ClientChannel;
import com.messenger.server.transport.RecordingChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SessionRegistryTest {

    private InMemoryUserRepository users;
    private SessionRegistry registry;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository()
                .put("alice", "h")
                .put("bob", "h")
                .put("charlie", "h");
        registry = new SessionRegistry(users);
    }

    @Test
    void register_returnsEmpty_whenNoPriorSession() {
        Optional<ClientChannel> previous = registry.register("alice", new RecordingChannel("alice"));
        assertThat(previous).isEmpty();
    }

    @Test
    void register_returnsPreviousChannel_whenUserAlreadyOnline() {
        RecordingChannel first  = new RecordingChannel("alice");
        RecordingChannel second = new RecordingChannel("alice");

        registry.register("alice", first);
        Optional<ClientChannel> previous = registry.register("alice", second);

        assertThat(previous).containsSame(first);
        assertThat(registry.findByUsername("alice")).containsSame(second);
    }

    @Test
    void register_broadcastsOnlineStatus_toAlreadyConnectedClients() {
        RecordingChannel bob = new RecordingChannel("bob");
        registry.register("bob", bob);

        RecordingChannel alice = new RecordingChannel("alice");
        registry.register("alice", alice);

        // Already-online Bob hears about Alice; Alice does not hear her own status.
        assertThat(bob.sent()).anyMatch(m -> isStatus(m, "alice", true));
        assertThat(alice.sent()).noneMatch(m -> isStatus(m, "alice", true));
    }

    @Test
    void register_doesNotNotifyLateJoinersAboutAlreadyOnlineUsers() {
        // Online state of pre-existing peers is delivered through the login
        // reply roster, not via USER_STATUS frames, so a fresh client must
        // not be retroactively told who is currently online.
        registry.register("bob", new RecordingChannel("bob"));

        RecordingChannel alice = new RecordingChannel("alice");
        registry.register("alice", alice);

        assertThat(alice.sent()).noneMatch(m -> isStatus(m, "bob", true));
    }

    @Test
    void unregister_broadcastsOfflineStatus_toRemainingClients() {
        RecordingChannel alice = new RecordingChannel("alice");
        RecordingChannel bob   = new RecordingChannel("bob");
        registry.register("alice", alice);
        registry.register("bob", bob);

        bob.sent().clear();
        registry.unregister("alice", alice);

        assertThat(bob.sent()).anyMatch(m -> isStatus(m, "alice", false));
        assertThat(registry.findByUsername("alice")).isEmpty();
    }

    @Test
    void unregister_isNoop_whenChannelDoesntOwnSlot() {
        RecordingChannel original = new RecordingChannel("alice");
        RecordingChannel intruder = new RecordingChannel("alice");
        registry.register("alice", original);

        registry.unregister("alice", intruder);

        assertThat(registry.findByUsername("alice")).containsSame(original);
    }

    @Test
    void roster_combinesAllUsers_withLiveOnlineFlag() {
        registry.register("bob", new RecordingChannel("bob"));

        List<UserInfo> roster = registry.roster();

        assertThat(roster).extracting(UserInfo::getUsername)
                .containsExactly("alice", "bob", "charlie");
        assertThat(roster).filteredOn(u -> u.getUsername().equals("bob"))
                .singleElement()
                .matches(UserInfo::isOnline);
        assertThat(roster).filteredOn(u -> !u.getUsername().equals("bob"))
                .allMatch(u -> !u.isOnline());
    }

    private static boolean isStatus(Message m, String username, boolean online) {
        return MessageType.USER_STATUS.equals(m.getType())
                && username.equals(m.getUsername())
                && Boolean.valueOf(online).equals(m.getOnline());
    }
}
