package ua.sumdu.frameworks.catalog.core.port;

import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;

import java.util.Optional;

public interface CatalogRepositoryPort {

    /** Books whose title or author contains {@code query} (case-insensitive); null query means all. */
    Page<Book> search(String query, PageRequest request);

    Optional<Book> findById(long id);

    Book add(String title, String author, int year);

    /** Empty when there is no such book. */
    Optional<Book> update(long id, String title, String author, int year);

    /** Deletes the book together with its comments; returns false when there is no such book. */
    boolean delete(long id);
}
