package sumdu.edu.ua.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/books")
public class BooksController {

    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private final CatalogService catalog;
    private final CommentService comments;
    private final CatalogProperties properties;

    public BooksController(CatalogService catalog, CommentService comments, CatalogProperties properties) {
        this.catalog = catalog;
        this.comments = comments;
        this.properties = properties;
    }

    @GetMapping
    Json.PageView list(@RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(required = false) Integer size,
                       @RequestParam(defaultValue = "id") String sort) {
        int pageSize = size == null ? properties.defaultPageSize() : size;
        PageRequest request = new PageRequest(page, pageSize, PageRequest.Sort.parse(sort));
        return Json.PageView.of(catalog.search(q, request), q, request.sort().toString());
    }

    @GetMapping("/{id}")
    Json.BookDetails show(@PathVariable long id) {
        Book book = catalog.get(positive("id", id));
        return Json.BookDetails.of(book, comments.list(id));
    }

    @GetMapping("/{id}/comments")
    List<Json.CommentView> comments(@PathVariable long id) {
        return comments.list(positive("id", id)).stream().map(Json.CommentView::of).toList();
    }

    @PostMapping("/{id}/comments")
    ResponseEntity<Json.CommentView> addComment(@PathVariable long id, @RequestBody Json.NewComment body) {
        Comment c = comments.add(positive("id", id), body.author(), body.text());
        log.info("Comment created: id={}, bookId={}, author={}, length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        return ResponseEntity.created(URI.create("/books/" + id + "/comments/" + c.id())).body(Json.CommentView.of(c));
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    ResponseEntity<Void> deleteComment(@PathVariable long id, @PathVariable long commentId) {
        Comment c = comments.delete(positive("id", id), positive("commentId", commentId));
        log.info("Comment deleted: id={}, bookId={}, author={}, createdAt={}",
                c.id(), c.bookId(), c.author(), c.createdAt());
        return ResponseEntity.noContent().build();
    }

    private static long positive(String name, long id) {
        if (id <= 0) {
            throw new ValidationException(name + " must be a positive integer");
        }
        return id;
    }
}
