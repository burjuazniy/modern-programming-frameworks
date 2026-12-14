package ua.sumdu.frameworks.catalog.core.error;

/**
 * Storage failure. Adapters wrap their own exceptions (SQLException and so on) into this one,
 * so core and web never see storage-specific types.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
