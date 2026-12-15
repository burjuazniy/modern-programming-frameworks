package sumdu.edu.ua.web;

import io.javalin.Javalin;
import io.javalin.http.HttpResponseException;
import io.javalin.http.staticfiles.Location;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.port.PersistenceProvider;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.time.Clock;
import java.util.ServiceLoader;

/** Entry point and composition root: builds the services and declares every route in one place. */
public class JavalinBookApp {

    private static final Logger log = LoggerFactory.getLogger(JavalinBookApp.class);

    public static void main(String[] args) {
        PersistenceProvider storage = ServiceLoader.load(PersistenceProvider.class)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No PersistenceProvider on the classpath"));
        create(storage).start(Integer.getInteger("catalog.port", 8080));
        log.info("Catalog started with storage {}", storage.description());
    }

    /** Returns the configured app without starting it, so tests can run it on a free port. */
    static Javalin create(PersistenceProvider storage) {
        CatalogService catalog = new CatalogService(storage.catalog());
        CommentService comments = new CommentService(storage.comments(), catalog, Clock.systemUTC());
        BooksController books = new BooksController(catalog, comments);

        Javalin app = Javalin.create(config -> {
            config.showJavalinBanner = false;
            config.http.prefer405over404 = true;
            config.staticFiles.add("/public", Location.CLASSPATH);
        });

        app.before(ctx -> log.info("Request {} {} from {}", ctx.method(), Errors.target(ctx), ctx.ip()));

        app.get("/books", books::list);
        app.get("/books/{id}", books::show);
        app.get("/books/{id}/comments", books::comments);
        app.post("/books/{id}/comments", books::addComment);
        app.delete("/books/{id}/comments/{commentId}", books::deleteComment);

        app.exception(ValidationException.class, (e, ctx) -> Errors.client(ctx, 400, e.getMessage()));
        app.exception(io.javalin.validation.ValidationException.class,
                (e, ctx) -> Errors.client(ctx, 400, Errors.describe(e)));
        app.exception(NotFoundException.class, (e, ctx) -> Errors.client(ctx, 404, e.getMessage()));
        app.exception(BusinessRuleException.class, (e, ctx) -> Errors.client(ctx, 409, e.getMessage()));
        // Javalin's own responses: unknown route (404), wrong method (405) and so on.
        app.exception(HttpResponseException.class, (e, ctx) -> Errors.client(ctx, e.getStatus(), e.getMessage()));
        app.exception(Exception.class, (e, ctx) -> Errors.server(ctx, e));

        // ctx.json() sets the type without a charset.
        app.after(ctx -> {
            if ("application/json".equals(ctx.res().getContentType())) {
                ctx.contentType("application/json;charset=utf-8");
            }
        });
        return app;
    }
}
