package com.messenger.server.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Single source of truth for building the HikariCP-managed connection pool
 * from {@link ApplicationProperties}. Kept as a factory class so the same
 * data source instance is reused by Liquibase, the user repository, and any
 * future component that needs JDBC access.
 */
public final class DataSourceFactory {

    private DataSourceFactory() {}

    public static HikariDataSource create(ApplicationProperties props) {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(props.jdbcUrl());
        cfg.setUsername(props.datasourceUsername());
        cfg.setPassword(props.datasourcePassword());
        cfg.setMaximumPoolSize(props.datasourcePoolMaxSize());
        cfg.setMinimumIdle(props.datasourcePoolMinIdle());
        cfg.setConnectionTimeout(props.datasourceConnectionTimeoutMs());
        cfg.setPoolName("messenger-pool");
        cfg.setInitializationFailTimeout(-1); // we have our own retry loop in MigrationRunner
        return new HikariDataSource(cfg);
    }
}
