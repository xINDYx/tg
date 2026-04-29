package com.messenger.server.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Typed wrapper around {@code application.properties}. Supports
 * {@code ${VAR:default}} placeholders resolved against environment variables
 * first and JVM system properties second — so the same file ships unchanged
 * to docker compose, where the compose file injects the env overrides.
 */
public final class ApplicationProperties {

    private static final String RESOURCE = "application.properties";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^:}]+)(?::([^}]*))?}");

    private final Properties props;

    private ApplicationProperties(Properties props) {
        this.props = props;
    }

    public static ApplicationProperties load() {
        Properties raw = new Properties();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) cl = ApplicationProperties.class.getClassLoader();
        try (InputStream in = cl.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Required resource not found on classpath: " + RESOURCE);
            }
            raw.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + RESOURCE, e);
        }
        Properties resolved = new Properties();
        for (String key : raw.stringPropertyNames()) {
            resolved.setProperty(key, resolve(raw.getProperty(key)));
        }
        return new ApplicationProperties(resolved);
    }

    private static String resolve(String value) {
        if (value == null) return "";
        Matcher m = PLACEHOLDER.matcher(value);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String name = m.group(1);
            String def = m.group(2);
            String env = System.getenv(name);
            String prop = env != null ? env : System.getProperty(name);
            String replacement = prop != null ? prop : (def != null ? def : "");
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString().trim();
    }

    public int serverPort() {
        return getInt("server.port");
    }

    public String jdbcUrl() {
        return getRequired("datasource.url");
    }

    public String datasourceUsername() {
        return getRequired("datasource.username");
    }

    public String datasourcePassword() {
        return getRequired("datasource.password");
    }

    public int datasourcePoolMaxSize() {
        return getInt("datasource.pool.max-size");
    }

    public int datasourcePoolMinIdle() {
        return getInt("datasource.pool.min-idle");
    }

    public long datasourceConnectionTimeoutMs() {
        return getLong("datasource.pool.connection-timeout-ms");
    }

    public int datasourceStartupRetries() {
        return getInt("datasource.startup.retries");
    }

    public long datasourceStartupRetryDelayMs() {
        return getLong("datasource.startup.retry-delay-ms");
    }

    public String liquibaseChangelog() {
        return getRequired("liquibase.changelog");
    }

    private String getRequired(String key) {
        String v = props.getProperty(key);
        if (v == null || v.isBlank()) {
            throw new IllegalStateException("Missing required configuration property: " + key);
        }
        return v;
    }

    private int getInt(String key) {
        try {
            return Integer.parseInt(getRequired(key));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Property '" + key + "' must be a number", e);
        }
    }

    private long getLong(String key) {
        try {
            return Long.parseLong(getRequired(key));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Property '" + key + "' must be a number", e);
        }
    }
}
