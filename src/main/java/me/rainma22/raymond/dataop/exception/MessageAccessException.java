package me.rainma22.raymond.dataop.exception;

/**
 * Thrown when reading, persisting, or cleaning up chat messages fails.
 */
public class MessageAccessException extends DataAccessException {
    public MessageAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
