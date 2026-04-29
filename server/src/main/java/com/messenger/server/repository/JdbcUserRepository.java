package com.messenger.server.repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC-backed {@link UserRepository}. Pure JDBC — no ORM is needed for the MVP
 * and avoiding one keeps the dependency surface minimal.
 */
public final class JdbcUserRepository implements UserRepository {

    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<String> findPasswordHash(String username) {
        final String sql = "SELECT password_hash FROM users WHERE username = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to look up user '" + username + "'", e);
        }
    }

    @Override
    public List<String> findAllUsernames() {
        final String sql = "SELECT username FROM users ORDER BY username";
        List<String> result = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(rs.getString(1));
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list users", e);
        }
        return result;
    }

    @Override
    public long countUsers() {
        final String sql = "SELECT COUNT(*) FROM users";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to count users", e);
        }
    }
}
