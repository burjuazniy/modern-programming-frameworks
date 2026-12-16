package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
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
