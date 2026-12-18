package ua.sumdu.frameworks.catalog.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.persistence.entity.CommentEntity;
import ua.sumdu.frameworks.catalog.persistence.repository.BookRepository;
import ua.sumdu.frameworks.catalog.persistence.repository.CommentRepository;
import ua.sumdu.frameworks.catalog.persistence.repository.UserRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class JpaCommentStore implements CommentRepositoryPort {

    private final CommentRepository comments;
    private final BookRepository books;
    private final UserRepository users;

    public JpaCommentStore(CommentRepository comments, BookRepository books, UserRepository users) {
        this.comments = comments;
        this.books = books;
        this.users = users;
    }

    @Override
    public List<Comment> findByBook(long bookId) {
        return comments.findByBookIdOrderByCreatedAtDescIdDesc(bookId).stream().map(CommentEntity::toComment).toList();
    }

    @Override
    public List<Comment> findByUser(long userId) {
        return comments.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream().map(CommentEntity::toComment).toList();
    }

    @Override
    public Optional<Comment> findById(long id) {
        return comments.findWithBookAndUserById(id).map(CommentEntity::toComment);
    }

    @Override
    public Comment add(long bookId, long userId, String text, Instant createdAt) {
        CommentEntity comment = new CommentEntity(
                books.findById(bookId).orElseThrow(), users.findById(userId).orElseThrow(), text, createdAt);
        return comments.save(comment).toComment();
    }

    // No UPDATE is written here: Hibernate compares the loaded entity with its snapshot at commit.
    @Override
    public boolean updateText(long id, String text) {
        return comments.findById(id).map(comment -> {
            comment.setText(text);
            return true;
        }).orElse(false);
    }

    @Override
    public boolean delete(long bookId, long commentId) {
        return comments.findById(commentId).filter(comment -> comment.getBook().getId() == bookId).map(comment -> {
            comments.delete(comment);
            return true;
        }).orElse(false);
    }
}
