package ua.sumdu.frameworks.catalog.persistence;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/** Creates the schema and fills an empty database with demo books and comments. */
@Component
class SchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);

    private final DataSource ds;

    SchemaInitializer(DataSource ds) {
        this.ds = ds;
    }

    @PostConstruct
    void init() throws SQLException {
        try (Connection c = ds.getConnection()) {
            if (!tableExists(c, "BOOKS")) {
                try (Statement st = c.createStatement()) {
                    for (String ddl : resource("/db/schema.sql").split(";")) {
                        if (!ddl.isBlank()) {
                            st.execute(ddl);
                        }
                    }
                }
            }
            if (isEmpty(c)) {
                seed(c);
            }
            log.info("Database ready: {}", c.getMetaData().getURL());
        }
    }

    // Checked through metadata rather than CREATE TABLE IF NOT EXISTS, so a read-only
    // database that already has the schema still opens.
    private static boolean tableExists(Connection c, String table) throws SQLException {
        try (ResultSet rs = c.getMetaData().getTables(null, null, table, null)) {
            return rs.next();
        }
    }

    private static boolean isEmpty(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM books")) {
            rs.next();
            return rs.getLong(1) == 0;
        }
    }

    private static void seed(Connection c) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO books (title, author, published_year) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            for (String line : resource("/db/books.csv").split("\n")) {
                if (line.isBlank()) {
                    continue;
                }
                String[] f = line.strip().split(";");
                ps.setString(1, f[0]);
                ps.setString(2, f[1]);
                ps.setInt(3, Integer.parseInt(f[2]));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    ids.add(keys.getLong(1));
                }
            }
        }
        // One comment is two days old, so the 24-hour delete rule can be seen without waiting.
        Instant now = Instant.now();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO comments (book_id, author, message, created_at) VALUES (?, ?, ?, ?)")) {
            addComment(ps, ids.get(0), "Олена", "Обов'язкова книга для кожного розробника.", now.minus(Duration.ofDays(2)));
            addComment(ps, ids.get(0), "Andrii", "Chapter about naming is the best one.", now.minus(Duration.ofHours(3)));
            addComment(ps, ids.get(7), "Ihor", "Good companion to Clean Code.", now.minus(Duration.ofHours(30)));
        }
    }

    private static void addComment(PreparedStatement ps, long bookId, String author, String text, Instant at)
            throws SQLException {
        ps.setLong(1, bookId);
        ps.setString(2, author);
        ps.setString(3, text);
        ps.setObject(4, OffsetDateTime.ofInstant(at, ZoneOffset.UTC));
        ps.executeUpdate();
    }

    private static String resource(String path) {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + path);
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                r.lines().forEach(l -> sb.append(l).append('\n'));
            }
            return sb.toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
