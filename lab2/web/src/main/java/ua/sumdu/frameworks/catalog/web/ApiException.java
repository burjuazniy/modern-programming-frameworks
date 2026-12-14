package ua.sumdu.frameworks.catalog.web;

/** HTTP-level problem found by the web layer itself, such as a malformed id or an unknown route. */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
