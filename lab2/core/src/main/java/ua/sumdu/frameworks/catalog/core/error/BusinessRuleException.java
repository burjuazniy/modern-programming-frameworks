package ua.sumdu.frameworks.catalog.core.error;

/** The request is valid but conflicts with the current state; the web layer answers 409. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
