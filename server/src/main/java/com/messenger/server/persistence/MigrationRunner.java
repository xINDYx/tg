package com.messenger.server.persistence;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Applies Liquibase changesets at startup. Retries the initial JDBC
 * connection so the server can come up alongside the database container in
 * docker compose without a hard ordering dependency.
 */
public final class MigrationRunner {

    private static final Logger log = LoggerFactory.getLogger(MigrationRunner.class);

    private final DataSource dataSource;
    private final String changelogPath;
    private final int startupRetries;
    private final long retryDelayMs;

    public MigrationRunner(DataSource dataSource,
                           String changelogPath,
                           int startupRetries,
                           long retryDelayMs) {
        this.dataSource = dataSource;
        this.changelogPath = changelogPath;
        this.startupRetries = startupRetries;
        this.retryDelayMs = retryDelayMs;
    }

    public void migrate() {
        log.info("Running Liquibase migrations from classpath: {}", changelogPath);
        try (Connection conn = openWithRetry()) {
            Database database = DatabaseFactory.getInstance()
                    .findCorrectDatabaseImplementation(new JdbcConnection(conn));
            try (Liquibase liquibase = new Liquibase(
                    changelogPath,
                    new ClassLoaderResourceAccessor(),
                    database)) {
                liquibase.update(new Contexts(), new LabelExpression());
            }
            log.info("Liquibase migrations applied successfully");
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Liquibase migration failed: " + e.getMessage(), e);
        }
    }

    private Connection openWithRetry() throws SQLException, InterruptedException {
        SQLException last = null;
        for (int attempt = 1; attempt <= startupRetries; attempt++) {
            try {
                Connection c = dataSource.getConnection();
                if (attempt > 1) {
                    log.info("Database is reachable after {} attempt(s)", attempt);
                }
                return c;
            } catch (SQLException e) {
                last = e;
                log.warn("Database not ready (attempt {}/{}): {}",
                        attempt, startupRetries, e.getMessage());
                Thread.sleep(retryDelayMs);
            }
        }
        throw last != null ? last : new SQLException("Database is unreachable");
    }
}
