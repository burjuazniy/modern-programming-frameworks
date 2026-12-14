package ua.sumdu.frameworks.catalog.core.error;

/** Input breaks a domain rule on its format; the web layer answers 400. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
