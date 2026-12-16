package ua.sumdu.frameworks.catalog.persistence;

import org.springframework.stereotype.Repository;
import ua.sumdu.frameworks.catalog.core.error.DataAccessException;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcCommentRepository implements CommentRepositoryPort {

    private static final String COLUMNS = "id, book_id, author, message, created_at";

    private final DataSource ds;

    public JdbcCommentRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public List<Comment> findByBook(long bookId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT " + COLUMNS + " FROM comments WHERE book_id = ? ORDER BY created_at DESC, id DESC")) {
            ps.setLong(1, bookId);
            List<Comment> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Reading comments failed", e);
        }
    }

    @Override
    public Optional<Comment> findById(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM comments WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Reading comment failed", e);
        }
    }

    @Override
    public Comment add(long bookId, String author, String text, Instant createdAt) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO comments (book_id, author, message, created_at) VALUES (?, ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, bookId);
            ps.setString(2, author);
            ps.setString(3, text);
            ps.setObject(4, OffsetDateTime.ofInstant(createdAt, ZoneOffset.UTC));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Comment(keys.getLong(1), bookId, author, text, createdAt);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Saving comment failed", e);
        }
    }

    @Override
    public boolean updateText(long id, String text) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE comments SET message = ? WHERE id = ?")) {
            ps.setString(1, text);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Updating comment failed", e);
        }
    }

    @Override
    public boolean delete(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM comments WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Deleting comment failed", e);
        }
    }

    private static Comment map(ResultSet rs) throws SQLException {
        return new Comment(rs.getLong("id"), rs.getLong("book_id"), rs.getString("author"), rs.getString("message"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }
}
