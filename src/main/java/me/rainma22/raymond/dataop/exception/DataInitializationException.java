package me.rainma22.raymond.dataop.exception;

/**
 * Thrown when initializing the backing database or repository fails.
 */
public class DataInitializationException extends DataAccessException {
    public DataInitializationException(String message, Throwable cause) {
        super(message, cause);
    }
}
