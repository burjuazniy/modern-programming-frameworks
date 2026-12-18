package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.User;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");

    private InMemoryPorts.Users users;
    private InMemoryPorts.Comments store;
    private CommentService service;

    @BeforeEach
    void setUp() {
        InMemoryPorts.Books books = new InMemoryPorts.Books();
        users = new InMemoryPorts.Users();
        store = new InMemoryPorts.Comments(books, users);
        service = new CommentService(store, new CatalogService(books), new UserService(users),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Comment stored(Duration age) {
        return store.add(1, 1, "Great book", NOW.minus(age));
    }

    @Test
    void deletesCommentYoungerThan24Hours() {
        Comment c = stored(Duration.ofHours(23).plusMinutes(59));
        service.delete(c.id());
        assertTrue(store.findById(c.id()).isEmpty());
    }

    @Test
    void deletesCommentExactly24HoursOld() {
        Comment c = stored(Duration.ofHours(24));
        service.delete(c.id());
        assertTrue(store.findById(c.id()).isEmpty());
    }

    @Test
    void refusesToDeleteCommentOlderThan24Hours() {
        Comment c = stored(Duration.ofHours(24).plusSeconds(1));
        assertThrows(BusinessRuleException.class, () -> service.delete(c.id()));
        assertTrue(store.findById(c.id()).isPresent());
    }

    @Test
    void deleteOfUnknownCommentIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.delete(42));
    }

    @Test
    void updatesTextAndKeepsTheRest() {
        Comment c = stored(Duration.ofHours(1));
        Comment changed = service.updateText(c.id(), "  Even better ");
        assertEquals(new Comment(c.id(), c.book(), c.user(), "Even better", c.createdAt()), changed);
        assertEquals(changed, service.get(c.id()));
    }

    @Test
    void refusesToUpdateOldUnknownOrEmpty() {
        long old = stored(Duration.ofHours(25)).id();
        long fresh = stored(Duration.ofHours(1)).id();
        assertThrows(BusinessRuleException.class, () -> service.updateText(old, "text"));
        assertThrows(NotFoundException.class, () -> service.updateText(42, "text"));
        assertThrows(ValidationException.class, () -> service.updateText(fresh, " "));
        assertEquals("Great book", service.get(fresh).text());
    }

    @Test
    void idsMustBePositive() {
        assertThrows(ValidationException.class, () -> service.get(0));
        assertThrows(ValidationException.class, () -> service.delete(-1));
        assertThrows(ValidationException.class, () -> service.list(0));
        assertThrows(ValidationException.class, () -> service.add(0, "Olena", "text"));
    }

    @Test
    void addStoresTrimmedCommentWithCurrentTime() {
        Comment c = service.add(1, "  Olena ", " Nice ");
        assertEquals("Olena", c.user().username());
        assertEquals("Clean Code", c.book().title());
        assertEquals(1, users.users.size());
        assertEquals("Nice", c.text());
        assertEquals(NOW, c.createdAt());
    }

    @Test
    void addValidatesAuthorAndText() {
        assertThrows(ValidationException.class, () -> service.add(1, " ", "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "a".repeat(65), "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "Olena", null));
        assertThrows(ValidationException.class, () -> service.add(1, "Olena", "t".repeat(1001)));
        assertEquals(1, users.users.size());
    }

    @Test
    void newAuthorBecomesUser() {
        User taras = service.add(2, "Taras", "Useful").user();
        assertEquals(2, users.users.size());
        assertEquals(taras, service.add(1, "Taras", "Also useful").user());
    }

    @Test
    void listsCommentsOfUserNewestFirst() {
        Comment older = stored(Duration.ofHours(5));
        Comment newer = service.add(2, "Olena", "Second");
        service.add(2, "Taras", "Not hers");
        assertEquals(List.of(newer, older), service.getCommentsByUser(1));
        assertThrows(NotFoundException.class, () -> service.getCommentsByUser(42));
    }

    @Test
    void addToUnknownBookIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.add(99, "Olena", "text"));
    }
}
