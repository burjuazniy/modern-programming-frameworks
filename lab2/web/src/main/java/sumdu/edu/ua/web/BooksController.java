package sumdu.edu.ua.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

@RestController
@RequestMapping("/books")
public class BooksController {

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
        Book book = catalog.get(id);
        return Json.BookDetails.of(book, comments.list(id));
    }
}
