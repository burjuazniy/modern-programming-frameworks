package ua.sumdu.frameworks.catalog.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.CommentTooOldException;
import ua.sumdu.frameworks.catalog.core.error.ForbiddenWordException;
import ua.sumdu.frameworks.catalog.core.error.InvalidCommentDeleteException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Transactional
public class CommentService {

    public static final int MAX_TEXT = 1000;
    public static final Duration CHANGE_WINDOW = Duration.ofHours(24);

    public static final Set<String> FORBIDDEN_WORDS = Set.of("казино", "спам", "casino", "spam");

    private static final Pattern NOT_LETTERS = Pattern.compile("\\P{L}+");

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
        String t = validText(text);
        User user = users.findByUsername(username);
        return comments.add(book.id(), user.id(), t, clock.instant());
    }

    /** The text may be changed only within 24 hours after the comment was created. */
    @RolesAllowed("ADMIN")
    public Comment updateText(long id, String text) {
        Comment comment = get(id);
        if (tooOld(comment.createdAt())) {
            throw new BusinessRuleException("Comment " + id + " is older than 24 hours and can no longer be changed");
        }
        String t = validText(text);
        if (!comments.updateText(id, t)) {
            throw notFound(id);
        }
        return new Comment(id, comment.book(), comment.user(), t, comment.createdAt());
    }

    /**
     * A comment may be deleted only within 24 hours after it was created. {@code createdAt} comes from the client and
     * can be forged, so it serves only as a cheap check before the database is asked: the stored time decides.
     */
    @RolesAllowed("ADMIN")
    public void delete(long bookId, long commentId, Instant createdAt) {
        if (bookId <= 0) {
            throw new InvalidCommentDeleteException("bookId", "must be a positive integer");
        }
        if (commentId <= 0) {
            throw new InvalidCommentDeleteException("commentId", "must be a positive integer");
        }
        if (createdAt == null) {
            throw new InvalidCommentDeleteException("createdAt", "is required");
        }
        if (tooOld(createdAt)) {
            throw new CommentTooOldException(commentId);
        }
        requireBook(bookId);
        Comment stored = get(commentId);
        if (tooOld(stored.createdAt())) {
            throw new CommentTooOldException(commentId);
        }
        if (!comments.delete(bookId, commentId)) {
            throw notFound(commentId);
        }
    }

    private boolean tooOld(Instant createdAt) {
        return Duration.between(createdAt, clock.instant()).compareTo(CHANGE_WINDOW) > 0;
    }

    private static String validText(String text) {
        String t = Rules.required("text", text, MAX_TEXT);
        for (String word : NOT_LETTERS.split(t.toLowerCase(Locale.ROOT))) {
            if (FORBIDDEN_WORDS.contains(word)) {
                throw new ForbiddenWordException(word);
            }
        }
        return t;
    }

    private Book requireBook(long bookId) {
        return catalog.get(Rules.positive("bookId", bookId));
    }

    private static NotFoundException notFound(long id) {
        return new NotFoundException("Comment " + id + " not found");
    }
}
