package ua.sumdu.frameworks.guestbook;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class CommentDao {

    private final DataSource ds;

    public CommentDao(DataSource ds) {
        this.ds = ds;
    }

    public List<Comment> findAllNewestFirst() throws SQLException {
        String sql = "SELECT id, author, message, created_at FROM comments ORDER BY id DESC";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Comment> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Comment(
                        rs.getLong("id"),
                        rs.getString("author"),
                        rs.getString("message"),
                        rs.getObject("created_at", OffsetDateTime.class).toString()));
            }
            return result;
        }
    }

    /** Returns the generated id. */
    public long insert(String author, String text) throws SQLException {
        String sql = "INSERT INTO comments (author, message) VALUES (?, ?)";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, author);
            ps.setString(2, text);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }
}
