package ua.sumdu.frameworks.catalog.core.model;

import java.time.Instant;
import java.util.Objects;

public record Comment(long id, long bookId, String author, String text, Instant createdAt) {

    public Comment {
        if (id <= 0 || bookId <= 0) {
            throw new IllegalArgumentException("Comment ids must be positive, got id=" + id + ", bookId=" + bookId);
        }
        if (author == null || author.isBlank() || text == null || text.isBlank()) {
            throw new IllegalArgumentException("Comment " + id + " must have an author and a text");
        }
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
