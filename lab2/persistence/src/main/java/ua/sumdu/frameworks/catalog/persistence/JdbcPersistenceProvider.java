package ua.sumdu.frameworks.catalog.persistence;

import org.h2.jdbcx.JdbcConnectionPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.frameworks.catalog.core.error.DataAccessException;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.PersistenceProvider;

import java.sql.SQLException;

/** H2 storage. The URL can be overridden with -Dcatalog.db.url=... */
public class JdbcPersistenceProvider implements PersistenceProvider {

    public static final String URL_PROPERTY = "catalog.db.url";
    public static final String DEFAULT_URL = "jdbc:h2:file:./data/catalog;AUTO_SERVER=TRUE";

    private static final Logger log = LoggerFactory.getLogger(JdbcPersistenceProvider.class);

    private final String url;
    private final JdbcCatalogRepository catalog;
    private final JdbcCommentRepository comments;

    /** Used by ServiceLoader. */
    public JdbcPersistenceProvider() {
        this(System.getProperty(URL_PROPERTY, DEFAULT_URL));
    }

    public JdbcPersistenceProvider(String url) {
        this.url = url;
        // A pool keeps connections open: H2 closes a file database when its last connection closes,
        // and reopening it (with AUTO_SERVER) on every request costs seconds.
        // It is also a DataSource, which the webapp class loader needs instead of DriverManager.
        JdbcConnectionPool ds = JdbcConnectionPool.create(url, "sa", "");
        try {
            SchemaInitializer.init(ds);
        } catch (SQLException e) {
            throw new DataAccessException("Database initialization failed for " + url, e);
        }
        this.catalog = new JdbcCatalogRepository(ds);
        this.comments = new JdbcCommentRepository(ds);
        log.info("Database ready: {}", url);
    }


    @Override
    public CatalogRepositoryPort catalog() {
        return catalog;
    }

    @Override
    public CommentRepositoryPort comments() {
        return comments;
    }

    @Override
    public String description() {
        return "H2 " + url;
    }
}
