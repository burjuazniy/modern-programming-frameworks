package ua.sumdu.frameworks.guestbook;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.h2.jdbcx.JdbcDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

@WebListener
public class AppInit implements ServletContextListener {

    public static final String DATA_SOURCE_ATTR = "guestbook.dataSource";
    static final String DB_URL = "jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE";

    private static final Logger log = LoggerFactory.getLogger(AppInit.class);

    private static final String DDL = """
            CREATE TABLE IF NOT EXISTS comments (
                id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                author     VARCHAR(64)   NOT NULL,
                message    VARCHAR(1000) NOT NULL,
                created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
            )""";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // A DataSource instead of DriverManager: DriverManager may not see the
        // H2 driver loaded by the webapp class loader.
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL(DB_URL);
        ds.setUser("sa");
        ds.setPassword("");

        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.execute(DDL);
        } catch (SQLException e) {
            throw new IllegalStateException("Database initialization failed", e);
        }

        sce.getServletContext().setAttribute(DATA_SOURCE_ATTR, ds);
        log.info("Database ready: {}", DB_URL);
    }
}
