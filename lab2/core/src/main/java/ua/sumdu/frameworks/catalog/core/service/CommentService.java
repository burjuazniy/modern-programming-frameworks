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
    public static final Duration CHANGE_WINDOW = Duration.ofHours(24);

    private final CommentRepositoryPort comments;
    private final CatalogService catalog;
    private final Clock clock;

    public CommentService(CommentRepositoryPort comments, CatalogService catalog, Clock clock) {
        this.comments = comments;
        this.catalog = catalog;
        this.clock = clock;
    }

    public List<Comment> list(long bookId) {
        requireBook(bookId);
        return comments.findByBook(bookId);
    }

    public Comment get(long id) {
        return comments.findById(CatalogService.positive("id", id))
                .orElseThrow(() -> notFound(id));
    }

    public Comment add(long bookId, String author, String text) {
        requireBook(bookId);
        String a = required("author", author, MAX_AUTHOR);
        String t = required("text", text, MAX_TEXT);
        return comments.add(bookId, a, t, clock.instant());
    }

    /** The text may be changed only within 24 hours after the comment was created. */
    public Comment updateText(long id, String text) {
        Comment comment = changeable(id, "changed");
        String t = required("text", text, MAX_TEXT);
        if (!comments.updateText(id, t)) {
            throw notFound(id);
        }
        return new Comment(id, comment.bookId(), comment.author(), t, comment.createdAt());
    }

    /** A comment may be deleted only within 24 hours after it was created. */
    public Comment delete(long id) {
        Comment comment = changeable(id, "deleted");
        if (!comments.delete(id)) {
            throw notFound(id);
        }
        return comment;
    }

    private Comment changeable(long id, String action) {
        Comment comment = get(id);
        Duration age = Duration.between(comment.createdAt(), clock.instant());
        if (age.compareTo(CHANGE_WINDOW) > 0) {
            throw new BusinessRuleException("Comment " + id + " is older than 24 hours and can no longer be " + action);
        }
        return comment;
    }

    private void requireBook(long bookId) {
        catalog.get(CatalogService.positive("bookId", bookId));
    }

    private static NotFoundException notFound(long id) {
        return new NotFoundException("Comment " + id + " not found");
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
