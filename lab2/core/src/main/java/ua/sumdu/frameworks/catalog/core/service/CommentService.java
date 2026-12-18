package ua.sumdu.frameworks.catalog.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

@Transactional
public class CommentService {

    public static final int MAX_TEXT = 1000;
    public static final Duration CHANGE_WINDOW = Duration.ofHours(24);

    private final CommentRepositoryPort comments;
    private final CatalogService catalog;
    private final UserService users;
    private final Clock clock;

    public CommentService(CommentRepositoryPort comments, CatalogService catalog, UserService users, Clock clock) {
        this.comments = comments;
        this.catalog = catalog;
        this.users = users;
        this.clock = clock;
    }

    public List<Comment> list(long bookId) {
        requireBook(bookId);
        return comments.findByBook(bookId);
    }

    public List<Comment> getCommentsByUser(long userId) {
        users.findById(userId);
        return comments.findByUser(userId);
    }

    public Comment get(long id) {
        return comments.findById(Rules.positive("id", id))
                .orElseThrow(() -> notFound(id));
    }

    /** {@code username} is the signed-in user, never a name typed into a form. */
    @RolesAllowed("ADMIN")
    public Comment add(long bookId, String username, String text) {
        Book book = requireBook(bookId);
        String t = Rules.required("text", text, MAX_TEXT);
        User user = users.findByUsername(username);
        return comments.add(book.id(), user.id(), t, clock.instant());
    }

    /** The text may be changed only within 24 hours after the comment was created. */
    @RolesAllowed("ADMIN")
    public Comment updateText(long id, String text) {
        Comment comment = changeable(id, "changed");
        String t = Rules.required("text", text, MAX_TEXT);
        if (!comments.updateText(id, t)) {
            throw notFound(id);
        }
        return new Comment(id, comment.book(), comment.user(), t, comment.createdAt());
    }

    /** A comment may be deleted only within 24 hours after it was created. */
    @RolesAllowed("ADMIN")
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

    private Book requireBook(long bookId) {
        return catalog.get(Rules.positive("bookId", bookId));
    }

    private static NotFoundException notFound(long id) {
        return new NotFoundException("Comment " + id + " not found");
    }
}
