package ua.sumdu.frameworks.catalog.core.model;

public record Book(long id, String title, String author, int year) {

    public Book {
        if (id <= 0) {
            throw new IllegalArgumentException("Book id must be positive, got " + id);
        }
        if (title == null || title.isBlank() || author == null || author.isBlank()) {
            throw new IllegalArgumentException("Book " + id + " must have a title and an author");
        }
    }
}
