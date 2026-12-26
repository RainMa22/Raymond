package me.rainma22.raymond.dataop.exception;

/**
 * Base unchecked exception for data access failures in the {@code dataop} layer.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
