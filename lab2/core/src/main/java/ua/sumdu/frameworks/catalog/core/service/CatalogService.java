package ua.sumdu.frameworks.catalog.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;

import java.util.List;

@Transactional
public class CatalogService {

    public static final List<String> SORT_FIELDS = List.of("id", "title", "author", "year");
    public static final int MAX_QUERY_LENGTH = 100;
    public static final int MAX_TITLE = 200;
    public static final int MAX_AUTHOR = 200;
    public static final int MIN_YEAR = 1000;
    public static final int MAX_YEAR = 2100;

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
        return books.findById(Rules.positive("id", id)).orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
    }

    @RolesAllowed("ADMIN")
    public Book add(String title, String author, int year) {
        return books.add(title(title), author(author), year(year));
    }

    @RolesAllowed("ADMIN")
    public Book update(long id, String title, String author, int year) {
        return books.update(Rules.positive("id", id), title(title), author(author), year(year))
                .orElseThrow(() -> new NotFoundException("Book " + id + " not found"));
    }

    /** Deletes the book with all its comments and returns what was deleted. */
    @RolesAllowed("ADMIN")
    public Book delete(long id) {
        Book book = get(id);
        if (!books.delete(id)) {
            throw new NotFoundException("Book " + id + " not found");
        }
        return book;
    }

    private static String title(String value) {
        return Rules.required("title", value, MAX_TITLE);
    }

    private static String author(String value) {
        return Rules.required("author", value, MAX_AUTHOR);
    }

    private static int year(int value) {
        if (value < MIN_YEAR || value > MAX_YEAR) {
            throw new ValidationException("year must be between " + MIN_YEAR + " and " + MAX_YEAR);
        }
        return value;
    }
}
