package com.messenger.server.repository;

/**
 * Wraps low-level {@link java.sql.SQLException}s so callers don't have to
 * declare or catch checked exceptions for routine queries.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
