package ua.sumdu.frameworks.catalog.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.persistence.entity.BookEntity;
import ua.sumdu.frameworks.catalog.persistence.repository.BookRepository;

import java.util.Map;
import java.util.Optional;

/** Joins the service's transaction or, when called on its own, opens one. */
@Repository
@Transactional
public class JpaCatalogStore implements CatalogRepositoryPort {

    // Sort properties come from this map only, never from the request text.
    private static final Map<String, Sort.Order> SORT_ORDERS = Map.of(
            "id", Sort.Order.by("id"),
            "title", Sort.Order.by("title").ignoreCase(),
            "author", Sort.Order.by("author").ignoreCase(),
            "year", Sort.Order.by("year"));

    private final BookRepository books;

    public JpaCatalogStore(BookRepository books) {
        this.books = books;
    }

    @Override
    public Page<Book> search(String query, PageRequest request) {
        Sort.Order order = SORT_ORDERS.get(request.sort().field());
        if (order == null) {
            throw new IllegalArgumentException("Unsupported sort field " + request.sort().field());
        }
        order = order.with(request.sort().descending() ? Sort.Direction.DESC : Sort.Direction.ASC);
        // Equal titles, authors or years keep a stable order between pages.
        Sort sort = "id".equals(order.getProperty()) ? Sort.by(order) : Sort.by(order, Sort.Order.asc("id"));
        Pageable pageable = org.springframework.data.domain.PageRequest.of(request.page() - 1, request.size(), sort);
        org.springframework.data.domain.Page<BookEntity> found = query == null
                ? books.findAll(pageable)
                : books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query, query, pageable);
        return new Page<>(found.map(BookEntity::toBook).getContent(), request.page(), request.size(),
                found.getTotalElements());
    }

    @Override
    public Optional<Book> findById(long id) {
        return books.findById(id).map(BookEntity::toBook);
    }

    @Override
    public Book add(String title, String author, int year) {
        return books.save(new BookEntity(title, author, year)).toBook();
    }

    @Override
    public Optional<Book> update(long id, String title, String author, int year) {
        return books.findById(id).map(book -> {
            book.update(title, author, year);
            return book.toBook();
        });
    }

    @Override
    public boolean delete(long id) {
        return books.findById(id).map(book -> {
            books.delete(book);
            return true;
        }).orElse(false);
    }
}
