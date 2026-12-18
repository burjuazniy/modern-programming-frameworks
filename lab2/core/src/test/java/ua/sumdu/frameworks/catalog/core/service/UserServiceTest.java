package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserServiceTest {

    private final UserService service = new UserService(new InMemoryPorts.Users());

    @Test
    void findsUserByIdAndName() {
        User olena = new User(1, "Olena", Role.USER);
        assertEquals(olena, service.findById(1));
        assertEquals(olena, service.findByUsername("Olena"));
    }

    @Test
    void rejectsUnknownUserAndInvalidId() {
        assertThrows(NotFoundException.class, () -> service.findById(42));
        assertThrows(NotFoundException.class, () -> service.findByUsername("Taras"));
        assertThrows(ValidationException.class, () -> service.findById(0));
    }
}
