package ua.sumdu.frameworks.catalog.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.ServletRegistration;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.frameworks.catalog.core.port.PersistenceProvider;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.time.Clock;
import java.util.ServiceLoader;

/** Composition root: picks the storage implementation, builds the services and registers the controller. */
@WebListener
public class AppInit implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(AppInit.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        PersistenceProvider storage = ServiceLoader.load(PersistenceProvider.class, ctx.getClassLoader())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No PersistenceProvider on the classpath"));

        CatalogService catalog = new CatalogService(storage.catalog());
        CommentService comments = new CommentService(storage.comments(), catalog, Clock.systemUTC());

        ServletRegistration.Dynamic books = ctx.addServlet("books", new BooksController(catalog, comments));
        books.addMapping("/books", "/books/*");
        log.info("Catalog started with storage {}", storage.description());
    }
}
