package sumdu.edu.ua.web;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/books")
public class ApiBooksController {

    public record PageView(List<Book> items, int page, int size, long totalItems, int totalPages) {
    }

    private final CatalogService catalog;
    private final CatalogProperties properties;

    public ApiBooksController(CatalogService catalog, CatalogProperties properties) {
        this.catalog = catalog;
        this.properties = properties;
    }

    @GetMapping
    PageView list(@RequestParam(required = false) String q,
                  @RequestParam(defaultValue = "1") int page,
                  @RequestParam(required = false) Integer size,
                  @RequestParam(defaultValue = "id") String sort) {
        int pageSize = size == null ? properties.defaultPageSize() : size;
        Page<Book> p = catalog.search(q, new PageRequest(page, pageSize, PageRequest.Sort.parse(sort)));
        return new PageView(p.items(), p.page(), p.size(), p.totalItems(), p.totalPages());
    }

    @GetMapping("/{id}")
    Book show(@PathVariable long id) {
        return catalog.get(id);
    }

    @PostMapping
    ResponseEntity<Book> add(@Valid @RequestBody BookForm body) {
        Book b = catalog.add(body.getTitle(), body.getAuthor(), body.getYear());
        return ResponseEntity.created(URI.create("/api/books/" + b.id())).body(b);
    }

    @PutMapping("/{id}")
    Book update(@PathVariable long id, @Valid @RequestBody BookForm body) {
        return catalog.update(id, body.getTitle(), body.getAuthor(), body.getYear());
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable long id) {
        catalog.delete(id);
        return ResponseEntity.noContent().build();
    }
}
