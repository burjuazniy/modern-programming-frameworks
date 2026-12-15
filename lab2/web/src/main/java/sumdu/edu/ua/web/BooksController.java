package sumdu.edu.ua.web;

import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

/** Route handlers; the routes themselves are declared in {@link JavalinBookApp}. */
public class BooksController {

    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private final CatalogService catalog;
    private final CommentService comments;

    public BooksController(CatalogService catalog, CommentService comments) {
        this.catalog = catalog;
        this.comments = comments;
    }

    void list(Context ctx) {
        String q = ctx.queryParam("q");
        int page = ctx.queryParamAsClass("page", Integer.class).getOrDefault(1);
        int size = ctx.queryParamAsClass("size", Integer.class).getOrDefault(PageRequest.DEFAULT_SIZE);
        String sort = ctx.queryParamAsClass("sort", String.class).getOrDefault("id");
        PageRequest request = new PageRequest(page, size, PageRequest.Sort.parse(sort));
        ctx.json(Json.PageView.of(catalog.search(q, request), q, request.sort().toString()));
    }

    void show(Context ctx) {
        Book book = catalog.get(id(ctx, "id"));
        ctx.json(Json.BookDetails.of(book, comments.list(book.id())));
    }

    void comments(Context ctx) {
        ctx.json(comments.list(id(ctx, "id")).stream().map(Json.CommentView::of).toList());
    }

    void addComment(Context ctx) {
        long bookId = id(ctx, "id");
        Json.NewComment body = ctx.bodyValidator(Json.NewComment.class).get();
        Comment c = comments.add(bookId, body.author(), body.text());
        log.info("Comment created: id={}, bookId={}, author={}, length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        ctx.status(201)
                .header("Location", "/books/" + bookId + "/comments/" + c.id())
                .json(Json.CommentView.of(c));
    }

    void deleteComment(Context ctx) {
        Comment c = comments.delete(id(ctx, "id"), id(ctx, "commentId"));
        log.info("Comment deleted: id={}, bookId={}, author={}, createdAt={}",
                c.id(), c.bookId(), c.author(), c.createdAt());
        ctx.status(204);
    }

    private static long id(Context ctx, String name) {
        return ctx.pathParamAsClass(name, Long.class)
                .check(id -> id > 0, "must be a positive integer")
                .get();
    }
}
