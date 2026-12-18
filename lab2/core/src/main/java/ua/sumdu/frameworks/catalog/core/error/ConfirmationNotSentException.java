package ua.sumdu.frameworks.catalog.core.error;

/** The confirmation code did not reach the user, so the account is not created. */
public class ConfirmationNotSentException extends RuntimeException {
    public ConfirmationNotSentException(String message, Throwable cause) {
        super(message, cause);
    }
}
