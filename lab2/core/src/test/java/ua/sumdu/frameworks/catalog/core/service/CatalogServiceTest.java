package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogServiceTest {

    private final InMemoryPorts.Books books = new InMemoryPorts.Books();
    private final CatalogService service = new CatalogService(books);

    private static PageRequest sortedBy(String sort) {
        return new PageRequest(1, 10, PageRequest.Sort.parse(sort));
    }

    @Test
    void acceptsKnownSortFieldsInBothDirections() {
        service.search(null, sortedBy("title"));
        service.search(null, sortedBy("-year"));
    }

    @Test
    void rejectsUnknownSortField() {
        assertThrows(ValidationException.class, () -> service.search(null, sortedBy("price")));
    }

    @Test
    void blankQueryMeansNoFilterAndQueryIsTrimmed() {
        service.search("   ", sortedBy("id"));
        assertNull(books.lastQuery);
        service.search("  fowler ", sortedBy("id"));
        assertEquals("fowler", books.lastQuery);
    }

    @Test
    void rejectsTooLongQuery() {
        assertThrows(ValidationException.class, () -> service.search("x".repeat(101), sortedBy("id")));
    }

    @Test
    void unknownBookIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.get(404));
    }

    @Test
    void bookIdMustBePositive() {
        assertThrows(ValidationException.class, () -> service.get(0));
    }

    @Test
    void addStoresTrimmedBook() {
        Book b = service.add("  Release It! ", " Michael Nygard ", 2018);
        assertEquals(new Book(3, "Release It!", "Michael Nygard", 2018), b);
        assertEquals(b, service.get(3));
    }

    @Test
    void addValidatesFields() {
        assertThrows(ValidationException.class, () -> service.add(" ", "Author", 2018));
        assertThrows(ValidationException.class, () -> service.add("t".repeat(201), "Author", 2018));
        assertThrows(ValidationException.class, () -> service.add("Title", null, 2018));
        assertThrows(ValidationException.class, () -> service.add("Title", "Author", 999));
        assertThrows(ValidationException.class, () -> service.add("Title", "Author", 2101));
        assertEquals(2, books.books.size());
    }

    @Test
    void updateChangesBookAndValidatesLikeAdd() {
        Book b = new Book(2, "Refactoring 2", "M. Fowler", 2019);
        assertEquals(b, service.update(2, " Refactoring 2 ", "M. Fowler", 2019));
        assertEquals(b, service.get(2));
        assertThrows(ValidationException.class, () -> service.update(2, " ", "M. Fowler", 2019));
        assertThrows(NotFoundException.class, () -> service.update(99, "Title", "Author", 2019));
    }

    @Test
    void deleteReturnsDeletedBookAndUnknownIsNotFound() {
        assertEquals("Refactoring", service.delete(2).title());
        assertThrows(NotFoundException.class, () -> service.get(2));
        assertThrows(NotFoundException.class, () -> service.delete(2));
    }

    @Test
    void pageRequestValidatesPageAndSize() {
        assertThrows(ValidationException.class, () -> new PageRequest(0, 10, PageRequest.Sort.parse("id")));
        assertThrows(ValidationException.class, () -> new PageRequest(1, 0, PageRequest.Sort.parse("id")));
        assertThrows(ValidationException.class, () -> new PageRequest(1, 101, PageRequest.Sort.parse("id")));
        assertEquals(20, new PageRequest(3, 10, PageRequest.Sort.parse("id")).offset());
    }

    @Test
    void sortParsesDirection() {
        PageRequest.Sort sort = PageRequest.Sort.parse("-title");
        assertEquals("title", sort.field());
        assertTrue(sort.descending());
        assertEquals("-title", sort.toString());
    }
}
