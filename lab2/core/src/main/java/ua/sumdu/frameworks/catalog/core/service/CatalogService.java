package ua.sumdu.frameworks.catalog.core.service;

import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;

import java.util.List;

public class CatalogService {

    public static final List<String> SORT_FIELDS = List.of("id", "title", "author", "year");
    public static final int MAX_QUERY_LENGTH = 100;

    private final CatalogRepositoryPort books;

    public CatalogService(CatalogRepositoryPort books) {
        this.books = books;
    }

    public Page<Book> search(String query, PageRequest request) {
        if (!SORT_FIELDS.contains(request.sort().field())) {
            throw new ValidationException("sort must be one of " + SORT_FIELDS + ", optionally prefixed with -");
        }
        String q = query == null ? null : query.strip();
        if (q != null && q.length() > MAX_QUERY_LENGTH) {
            throw new ValidationException("q must be at most " + MAX_QUERY_LENGTH + " characters");
        }
        return books.search(q == null || q.isEmpty() ? null : q, request);
    }

    public Book get(long id) {
        return books.findById(positive("id", id)).orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
    }

    static long positive(String field, long id) {
        if (id <= 0) {
            throw new ValidationException(field + " must be a positive integer");
        }
        return id;
    }
}
