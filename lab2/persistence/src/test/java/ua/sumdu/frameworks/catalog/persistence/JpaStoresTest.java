package ua.sumdu.frameworks.catalog.persistence;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import ua.sumdu.frameworks.catalog.core.error.UsernameTakenException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the Flyway migrations on an in-memory H2; "validate" makes Hibernate compare every entity with the tables
 * they create. Each test is rolled back, so every test sees the demo data from V2.
 */
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@Import({JpaCatalogStore.class, JpaCommentStore.class, JpaUserStore.class})
class JpaStoresTest {

    @Autowired
    private JpaCatalogStore books;

    @Autowired
    private JpaCommentStore comments;

    @Autowired
    private JpaUserStore users;

    @Autowired
    private TestEntityManager em;

    @Autowired
    private EntityManagerFactory emf;

    private static PageRequest page(int page, int size, String sort) {
        return new PageRequest(page, size, PageRequest.Sort.parse(sort));
    }

    /** Writes pending changes and forgets loaded entities, so the next read really goes to the database. */
    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Test
    void pagesThroughSeededBooks() {
        Page<Book> first = books.search(null, page(1, 7, "id"));
        Page<Book> last = books.search(null, page(3, 7, "id"));
        assertEquals(20, first.totalItems());
        assertEquals(3, first.totalPages());
        assertEquals(7, first.items().size());
        assertEquals(6, last.items().size());
        assertEquals("Clean Code", first.items().get(0).title());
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
        assertEquals(0, books.search("_", page(1, 10, "id")).totalItems());
    }

    @Test
    void sortsDescendingByYearAndEqualYearsById() {
        List<Book> items = books.search(null, page(1, 20, "-year")).items();
        assertEquals(2022, items.get(0).year());
        for (int i = 1; i < items.size(); i++) {
            Book a = items.get(i - 1);
            Book b = items.get(i);
            assertTrue(a.year() > b.year() || a.year() == b.year() && a.id() < b.id(), a + " before " + b);
        }
    }

    @Test
    void addsAndDeletesBookWithItsComments() {
        Book saved = books.add("Кобзар", "Тарас Шевченко", 1840);
        flushAndClear();
        assertEquals(saved, books.findById(saved.id()).orElseThrow());
        assertEquals(21, books.search(null, page(1, 1, "id")).totalItems());

        Book cleanCode = books.findById(1).orElseThrow();
        assertEquals(2, comments.findByBook(cleanCode.id()).size());
        assertTrue(books.delete(cleanCode.id()));
        flushAndClear();
        assertTrue(books.findById(cleanCode.id()).isEmpty());
        assertTrue(comments.findByBook(cleanCode.id()).isEmpty());
        assertTrue(comments.findById(1).isEmpty());
        assertFalse(books.delete(cleanCode.id()));
    }

    @Test
    void findsAndAddsUsers() {
        assertEquals(List.of("Andrii", "Ihor", "Олена"), users.findAll().stream().map(User::username).toList());
        User taras = users.addEnabled("Тарас", "hash", Role.USER);
        flushAndClear();
        assertEquals(taras, users.findByUsername("Тарас").orElseThrow());
        assertEquals(taras, users.findById(taras.id()).orElseThrow());
        assertTrue(users.findByUsername("taras").isEmpty());
    }

    @Test
    void updatesBook() {
        Book changed = books.update(2, "Refactoring 2", "M. Fowler", 2019).orElseThrow();
        flushAndClear();
        assertEquals(new Book(2, "Refactoring 2", "M. Fowler", 2019), changed);
        assertEquals(changed, books.findById(2).orElseThrow());
        assertTrue(books.update(999, "Title", "Author", 2019).isEmpty());
    }

    @Test
    void seededUsersHaveNoAccountAndNobodyIsAdmin() {
        assertTrue(users.findAccount("Олена").isEmpty());
        assertFalse(users.existsEnabled(Role.ADMIN));
        users.addEnabled("admin", "hash", Role.ADMIN);
        flushAndClear();
        assertTrue(users.existsEnabled(Role.ADMIN));
    }

    @Test
    void pendingAccountIsEnabledByItsCodeOnce() {
        Instant now = Instant.parse("2026-12-18T12:00:00Z");
        users.addPending("taras", "taras@example.com", "hash", "code", now);
        assertFalse(users.findAccount("taras").orElseThrow().enabled());
        assertTrue(users.enable("other", now.minusSeconds(1)).isEmpty());
        assertTrue(users.enable("code", now).isEmpty());
        assertTrue(users.enable("code", now.minusSeconds(1)).isPresent());
        flushAndClear();
        assertTrue(users.findAccount("taras").orElseThrow().enabled());
        assertTrue(users.enable("code", now.minusSeconds(1)).isEmpty());
    }

    @Test
    void onlyExpiredPendingAccountsAreDeleted() {
        Instant now = Instant.parse("2026-12-18T12:00:00Z");
        users.addEnabled("enabled", "hash", Role.USER);
        users.addPending("expired", "e@example.com", "hash", "code1", now);
        users.addPending("waiting", "w@example.com", "hash", "code2", now.plusSeconds(1));
        users.deleteExpiredPending(now);
        assertEquals(List.of("Andrii", "enabled", "Ihor", "waiting", "Олена"),
                users.findAll().stream().map(User::username).toList());
        users.addPending("expired", "e@example.com", "hash", "code3", now);
    }

    @Test
    void sameUsernameTwiceIsReportedAsTaken() {
        Instant later = Instant.parse("2026-12-19T12:00:00Z");
        assertThrows(UsernameTakenException.class,
                () -> users.addPending("Олена", "o@example.com", "hash", "code", later));
    }

    @Test
    void createsReadsUpdatesAndDeletesComments() {
        Book book = books.search("legacy", page(1, 1, "id")).items().get(0);
        User taras = users.addEnabled("Тарас", "hash", Role.USER);
        Instant at = Instant.parse("2026-12-14T10:15:30.123456Z");
        Comment saved = comments.add(book.id(), taras.id(), "Корисна книга", at);
        flushAndClear();

        Comment read = comments.findById(saved.id()).orElseThrow();
        assertEquals(new Comment(saved.id(), book, taras, "Корисна книга", at), read);
        assertEquals(List.of(saved.id()), comments.findByBook(book.id()).stream().map(Comment::id).toList());

        assertTrue(comments.updateText(saved.id(), "Дуже корисна книга"));
        flushAndClear();
        assertEquals("Дуже корисна книга", comments.findById(saved.id()).orElseThrow().text());

        assertFalse(comments.delete(book.id() + 1, saved.id()));
        assertTrue(comments.delete(book.id(), saved.id()));
        flushAndClear();
        assertFalse(comments.updateText(saved.id(), "text"));
        assertFalse(comments.delete(book.id(), saved.id()));
        assertTrue(comments.findById(saved.id()).isEmpty());
    }

    @Test
    void commentsOfUserComeNewestFirstWithBooksInOneQuery() {
        long olena = users.findByUsername("Олена").orElseThrow().id();
        flushAndClear();
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        List<Comment> list = comments.findByUser(olena);

        assertEquals(List.of("Domain-Driven Design", "Clean Code"), list.stream().map(c -> c.book().title()).toList());
        assertEquals(1, stats.getPrepareStatementCount());
    }
}
