package ua.sumdu.frameworks.catalog.core.service;

import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

public class CommentService {

    public static final int MAX_AUTHOR = 64;
    public static final int MAX_TEXT = 1000;
    public static final Duration DELETE_WINDOW = Duration.ofHours(24);

    private final CommentRepositoryPort comments;
    private final CatalogService catalog;
    private final Clock clock;

    public CommentService(CommentRepositoryPort comments, CatalogService catalog, Clock clock) {
        this.comments = comments;
        this.catalog = catalog;
        this.clock = clock;
    }

    public List<Comment> list(long bookId) {
        catalog.get(bookId);
        return comments.findByBook(bookId);
    }

    public Comment add(long bookId, String author, String text) {
        catalog.get(bookId);
        String a = required("author", author, MAX_AUTHOR);
        String t = required("text", text, MAX_TEXT);
        return comments.add(bookId, a, t, clock.instant());
    }

    /** A comment may be deleted only within 24 hours after it was created. */
    public Comment delete(long bookId, long commentId) {
        Comment comment = comments.findById(commentId)
                .filter(c -> c.bookId() == bookId)
                .orElseThrow(() -> new NotFoundException("Comment " + commentId + " of book " + bookId + " not found"));
        Duration age = Duration.between(comment.createdAt(), clock.instant());
        if (age.compareTo(DELETE_WINDOW) > 0) {
            throw new BusinessRuleException("Comment " + commentId + " is older than 24 hours and can no longer be deleted");
        }
        comments.delete(commentId);
        return comment;
    }

    private static String required(String field, String value, int max) {
        String v = value == null ? "" : value.strip();
        if (v.isEmpty()) {
            throw new ValidationException(field + " is required");
        }
        if (v.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters");
        }
        return v;
    }
}
