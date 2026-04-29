package com.messenger.server.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Test fake of {@link UserRepository}. Stores hashes verbatim so tests don't
 * need a real password hasher unless they're testing one.
 */
public final class InMemoryUserRepository implements UserRepository {

    private final Map<String, String> usernameToHash = new LinkedHashMap<>();

    public InMemoryUserRepository put(String username, String hash) {
        usernameToHash.put(username, hash);
        return this;
    }

    @Override
    public Optional<String> findPasswordHash(String username) {
        return Optional.ofNullable(usernameToHash.get(username));
    }

    @Override
    public List<String> findAllUsernames() {
        List<String> sorted = new ArrayList<>(usernameToHash.keySet());
        Collections.sort(sorted);
        return sorted;
    }

    @Override
    public long countUsers() {
        return usernameToHash.size();
    }
}
