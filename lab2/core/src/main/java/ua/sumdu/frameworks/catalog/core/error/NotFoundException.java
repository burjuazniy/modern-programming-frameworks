package ua.sumdu.frameworks.catalog.core.error;

/** The requested entity does not exist; the web layer answers 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
