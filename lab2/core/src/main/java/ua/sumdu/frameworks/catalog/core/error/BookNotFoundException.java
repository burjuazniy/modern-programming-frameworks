package ua.sumdu.frameworks.catalog.core.error;

public class BookNotFoundException extends NotFoundException {
    public BookNotFoundException(long id) {
        super("Book " + id + " not found");
    }
}
