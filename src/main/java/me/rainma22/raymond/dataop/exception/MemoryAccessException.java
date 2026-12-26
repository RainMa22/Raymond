package me.rainma22.raymond.dataop.exception;

/**
 * Thrown when reading or saving bot memory records fails.
 */
public class MemoryAccessException extends DataAccessException {
    public MemoryAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
