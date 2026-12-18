package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import ua.sumdu.frameworks.catalog.core.error.BookNotFoundException;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.CommentTooOldException;
import ua.sumdu.frameworks.catalog.core.error.ForbiddenWordException;
import ua.sumdu.frameworks.catalog.core.error.InvalidCommentDeleteException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");

    private InMemoryPorts.Users users;
    private InMemoryPorts.Comments store;
    private CommentService service;
    private final CommentRepositoryPort repo = mock(CommentRepositoryPort.class);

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

    /** The delete tests use a mocked port to see whether the service reached the repository at all. */
    private CommentService withMockedRepo() {
        return new CommentService(repo, new CatalogService(new InMemoryPorts.Books()), new UserService(users),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void repoHolds(Duration age) {
        when(repo.findById(5)).thenReturn(Optional.of(new Comment(5, new Book(1, "Clean Code", "Robert C. Martin", 2008),
                new User(1, "Olena", Role.USER), "Great book", NOW.minus(age))));
        when(repo.delete(1, 5)).thenReturn(true);
    }

    @ParameterizedTest
    @CsvSource({"0, 5, bookId", "-1, 5, bookId", "1, 0, commentId", "1, -5, commentId"})
    void deleteRefusesInvalidIds(long bookId, long commentId, String field) {
        InvalidCommentDeleteException e = assertThrows(InvalidCommentDeleteException.class,
                () -> withMockedRepo().delete(bookId, commentId, NOW));
        assertEquals(field, e.field());
        verifyNoInteractions(repo);
    }

    @Test
    void deleteRefusesMissingCreatedAt() {
        InvalidCommentDeleteException e = assertThrows(InvalidCommentDeleteException.class,
                () -> withMockedRepo().delete(1, 5, null));
        assertEquals("createdAt", e.field());
        verifyNoInteractions(repo);
    }

    @Test
    void deleteRefusesCommentOlderThan24Hours() {
        Instant old = NOW.minus(Duration.ofHours(24).plusSeconds(1));
        assertThrows(CommentTooOldException.class, () -> withMockedRepo().delete(1, 5, old));
        verifyNoInteractions(repo);
    }

    @Test
    void deleteCallsTheRepositoryForValidData() {
        repoHolds(Duration.ofHours(1));
        withMockedRepo().delete(1, 5, NOW.minus(Duration.ofHours(1)));
        verify(repo).delete(1, 5);
    }

    @Test
    void deleteAcceptsCommentExactly24HoursOld() {
        repoHolds(Duration.ofHours(24));
        withMockedRepo().delete(1, 5, NOW.minus(Duration.ofHours(24)));
        verify(repo).delete(1, 5);
    }

    @Test
    void deleteTrustsTheStoredTimeNotTheSentOne() {
        repoHolds(Duration.ofHours(25));
        assertThrows(CommentTooOldException.class, () -> withMockedRepo().delete(1, 5, NOW));
        verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void deleteReportsUnknownBookAndComment() {
        assertThrows(BookNotFoundException.class, () -> withMockedRepo().delete(99, 5, NOW));
        verifyNoInteractions(repo);
        assertThrows(NotFoundException.class, () -> withMockedRepo().delete(1, 42, NOW));
        // The comment exists, but under book 1.
        repoHolds(Duration.ofHours(1));
        assertThrows(NotFoundException.class, () -> withMockedRepo().delete(2, 5, NOW));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Це спам", "СПАМ!", "best casino, really", "Spam"})
    void refusesForbiddenWords(String text) {
        assertThrows(ForbiddenWordException.class, () -> service.add(1, "Olena", text));
        long id = stored(Duration.ofHours(1)).id();
        assertThrows(ForbiddenWordException.class, () -> service.updateText(id, text));
        assertEquals("Great book", service.get(id).text());
    }

    @Test
    void forbiddenWordInsideAnotherWordIsFine() {
        assertEquals("Антиспамовий фільтр", service.add(1, "Olena", "Антиспамовий фільтр").text());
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
        assertThrows(ValidationException.class, () -> service.list(0));
        assertThrows(ValidationException.class, () -> service.add(0, "Olena", "text"));
    }

    @Test
    void addStoresTrimmedCommentWithCurrentTime() {
        Comment c = service.add(1, "Olena", " Nice ");
        assertEquals("Olena", c.user().username());
        assertEquals("Clean Code", c.book().title());
        assertEquals("Nice", c.text());
        assertEquals(NOW, c.createdAt());
    }

    @Test
    void addNeedsExistingUserAndText() {
        assertThrows(NotFoundException.class, () -> service.add(1, "Taras", "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "Olena", null));
        assertThrows(ValidationException.class, () -> service.add(1, "Olena", "t".repeat(1001)));
        assertEquals(1, users.users.size());
    }

    @Test
    void listsCommentsOfUserNewestFirst() {
        Comment older = stored(Duration.ofHours(5));
        Comment newer = service.add(2, "Olena", "Second");
        users.addEnabled("Taras", "hash", Role.USER);
        service.add(2, "Taras", "Not hers");
        assertEquals(List.of(newer, older), service.getCommentsByUser(1));
        assertThrows(NotFoundException.class, () -> service.getCommentsByUser(42));
    }

    @Test
    void addToUnknownBookIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.add(99, "Olena", "text"));
    }
}
