package ua.sumdu.frameworks.catalog.persistence;

import org.springframework.stereotype.Repository;
import ua.sumdu.frameworks.catalog.core.error.DataAccessException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcCatalogRepository implements CatalogRepositoryPort {

    // Sort columns come from this map only, never from the request text, so ORDER BY cannot be injected.
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "id", "id", "title", "LOWER(title)", "author", "LOWER(author)", "year", "published_year");

    private static final String WHERE_QUERY = " WHERE LOWER(title) LIKE ? OR LOWER(author) LIKE ?";

    private final DataSource ds;

    public JdbcCatalogRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public Page<Book> search(String query, PageRequest request) {
        String column = SORT_COLUMNS.get(request.sort().field());
        if (column == null) {
            throw new IllegalArgumentException("Unsupported sort field " + request.sort().field());
        }
        String where = query == null ? "" : WHERE_QUERY;
        String order = " ORDER BY " + column + (request.sort().descending() ? " DESC" : " ASC") + ", id ASC";
        try (Connection c = ds.getConnection()) {
            long total;
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM books" + where)) {
                bindQuery(ps, query);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            List<Book> items = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, title, author, published_year FROM books" + where + order + " LIMIT ? OFFSET ?")) {
                int i = bindQuery(ps, query);
                ps.setInt(i++, request.size());
                ps.setInt(i, request.offset());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(map(rs));
                    }
                }
            }
            return new Page<>(items, request.page(), request.size(), total);
        } catch (SQLException e) {
            throw new DataAccessException("Book search failed", e);
        }
    }

    @Override
    public Optional<Book> findById(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT id, title, author, published_year FROM books WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Book lookup failed", e);
        }
    }

    @Override
    public Book add(String title, String author, int year) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO books (title, author, published_year) VALUES (?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, year);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Book(keys.getLong(1), title, author, year);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Saving book failed", e);
        }
    }

    /** Returns the index of the next parameter. */
    private static int bindQuery(PreparedStatement ps, String query) throws SQLException {
        if (query == null) {
            return 1;
        }
        String like = "%" + escapeLike(query.toLowerCase()) + "%";
        ps.setString(1, like);
        ps.setString(2, like);
        return 3;
    }

    // H2's default LIKE escape character is backslash.
    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static Book map(ResultSet rs) throws SQLException {
        return new Book(rs.getLong("id"), rs.getString("title"), rs.getString("author"), rs.getInt("published_year"));
    }
}
