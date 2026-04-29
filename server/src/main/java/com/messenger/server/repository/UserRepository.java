package com.messenger.server.repository;

import java.util.List;
import java.util.Optional;

/**
 * Read-only access to the user catalogue. Kept as an interface so the
 * service layer is decoupled from the JDBC implementation and can be tested
 * against an in-memory fake.
 */
public interface UserRepository {

    Optional<String> findPasswordHash(String username);

    List<String> findAllUsernames();

    long countUsers();
}
