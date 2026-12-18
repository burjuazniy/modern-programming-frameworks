package ua.sumdu.frameworks.catalog.core.model;

import java.time.Instant;
import java.util.Objects;

public record Comment(long id, Book book, User user, String text, Instant createdAt) {

    public Comment {
        if (id <= 0) {
            throw new IllegalArgumentException("Comment id must be positive, got " + id);
        }
        Objects.requireNonNull(book, "book");
        Objects.requireNonNull(user, "user");
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Comment " + id + " must have a text");
        }
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
