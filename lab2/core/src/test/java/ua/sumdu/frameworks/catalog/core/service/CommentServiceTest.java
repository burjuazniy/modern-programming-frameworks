package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Comment;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");

    private InMemoryPorts.Comments store;
    private CommentService service;

    @BeforeEach
    void setUp() {
        store = new InMemoryPorts.Comments();
        CatalogService catalog = new CatalogService(new InMemoryPorts.Books());
        service = new CommentService(store, catalog, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Comment stored(Duration age) {
        return store.add(1, "Olena", "Great book", NOW.minus(age));
    }

    @Test
    void deletesCommentYoungerThan24Hours() {
        Comment c = stored(Duration.ofHours(23).plusMinutes(59));
        service.delete(1, c.id());
        assertTrue(store.findById(c.id()).isEmpty());
    }

    @Test
    void deletesCommentExactly24HoursOld() {
        Comment c = stored(Duration.ofHours(24));
        service.delete(1, c.id());
        assertTrue(store.findById(c.id()).isEmpty());
    }

    @Test
    void refusesToDeleteCommentOlderThan24Hours() {
        Comment c = stored(Duration.ofHours(24).plusSeconds(1));
        assertThrows(BusinessRuleException.class, () -> service.delete(1, c.id()));
        assertTrue(store.findById(c.id()).isPresent());
    }

    @Test
    void deleteOfUnknownCommentIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.delete(1, 42));
    }

    @Test
    void deleteThroughAnotherBookIsNotFound() {
        Comment c = stored(Duration.ofMinutes(5));
        assertThrows(NotFoundException.class, () -> service.delete(2, c.id()));
    }

    @Test
    void addStoresTrimmedCommentWithCurrentTime() {
        Comment c = service.add(1, "  Olena ", " Nice ");
        assertEquals("Olena", c.author());
        assertEquals("Nice", c.text());
        assertEquals(NOW, c.createdAt());
    }

    @Test
    void addValidatesAuthorAndText() {
        assertThrows(ValidationException.class, () -> service.add(1, " ", "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "a".repeat(65), "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "Olena", null));
        assertThrows(ValidationException.class, () -> service.add(1, "Olena", "t".repeat(1001)));
    }

    @Test
    void addToUnknownBookIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.add(99, "Olena", "text"));
    }
}
