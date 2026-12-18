package ua.sumdu.frameworks.catalog.core.port;

import ua.sumdu.frameworks.catalog.core.model.Comment;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CommentRepositoryPort {

    /** Newest first. */
    List<Comment> findByBook(long bookId);

    /** Newest first. */
    List<Comment> findByUser(long userId);

    Optional<Comment> findById(long id);

    Comment add(long bookId, long userId, String text, Instant createdAt);

    /** Returns false when there is no such comment. */
    boolean updateText(long id, String text);

    /** Returns false when the book has no such comment. */
    boolean delete(long bookId, long commentId);
}
