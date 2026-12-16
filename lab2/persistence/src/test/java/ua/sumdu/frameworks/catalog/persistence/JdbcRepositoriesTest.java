package ua.sumdu.frameworks.catalog.persistence;

import org.h2.jdbcx.JdbcConnectionPool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoriesTest {

    private CatalogRepositoryPort books;
    private CommentRepositoryPort comments;

    @BeforeEach
    void setUp() throws Exception {
        // A fresh named in-memory database per test, seeded with the demo data.
        var ds = JdbcConnectionPool.create("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        new SchemaInitializer(ds).init();
        books = new JdbcCatalogRepository(ds);
        comments = new JdbcCommentRepository(ds);
    }

    private static PageRequest page(int page, int size, String sort) {
        return new PageRequest(page, size, PageRequest.Sort.parse(sort));
    }

    @Test
    void pagesThroughSeededBooks() {
        Page<Book> first = books.search(null, page(1, 7, "id"));
        Page<Book> last = books.search(null, page(3, 7, "id"));
        assertEquals(20, first.totalItems());
        assertEquals(3, first.totalPages());
        assertEquals(7, first.items().size());
        assertEquals(6, last.items().size());
    }

    @Test
    void searchesTitleAndAuthorCaseInsensitively() {
        Page<Book> fowler = books.search("FOWLER", page(1, 10, "title"));
        assertEquals(List.of("Patterns of Enterprise Application Architecture", "Refactoring"),
                fowler.items().stream().map(Book::title).toList());
        assertEquals(1, books.search("legacy", page(1, 10, "id")).totalItems());
    }

    @Test
    void likeWildcardsInQueryAreLiteral() {
        assertEquals(0, books.search("%", page(1, 10, "id")).totalItems());
    }

    @Test
    void sortsDescendingByYear() {
        List<Book> items = books.search(null, page(1, 3, "-year")).items();
        assertEquals(2022, items.get(0).year());
        assertTrue(items.get(0).year() >= items.get(1).year());
    }

    @Test
    void addsBook() {
        Book saved = books.add("Кобзар", "Тарас Шевченко", 1840);
        assertEquals(saved, books.findById(saved.id()).orElseThrow());
        assertEquals(21, books.search(null, page(1, 1, "id")).totalItems());
    }

    @Test
    void createsReadsUpdatesAndDeletesComments() {
        Book book = books.search("legacy", page(1, 1, "id")).items().get(0);
        Instant at = Instant.parse("2026-12-14T10:15:30Z");
        Comment saved = comments.add(book.id(), "Тарас", "Корисна книга", at);

        Comment read = comments.findById(saved.id()).orElseThrow();
        assertEquals("Тарас", read.author());
        assertEquals(at, read.createdAt());
        assertEquals(List.of(saved.id()), comments.findByBook(book.id()).stream().map(Comment::id).toList());

        assertTrue(comments.updateText(saved.id(), "Дуже корисна книга"));
        assertEquals(new Comment(saved.id(), book.id(), "Тарас", "Дуже корисна книга", at),
                comments.findById(saved.id()).orElseThrow());

        assertTrue(comments.delete(saved.id()));
        assertFalse(comments.updateText(saved.id(), "text"));
        assertFalse(comments.delete(saved.id()));
        assertTrue(comments.findById(saved.id()).isEmpty());
    }
}
