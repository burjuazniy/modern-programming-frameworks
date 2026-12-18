package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserServiceTest {

    private final InMemoryPorts.Users users = new InMemoryPorts.Users();
    private final UserService service = new UserService(users);

    @Test
    void findsExistingUserByTrimmedName() {
        assertEquals(new User(1, "Olena", Role.USER), service.findOrCreate(" Olena "));
        assertEquals(1, users.users.size());
    }

    @Test
    void newNameBecomesUserWithUserRole() {
        User taras = service.findOrCreate("Taras");
        assertEquals(new User(2, "Taras", Role.USER), taras);
        assertEquals(taras, service.findById(2));
    }

    @Test
    void rejectsBlankOrLongNameAndUnknownOrInvalidId() {
        assertThrows(ValidationException.class, () -> service.findOrCreate(" "));
        assertThrows(ValidationException.class, () -> service.findOrCreate("a".repeat(65)));
        assertThrows(NotFoundException.class, () -> service.findById(42));
        assertThrows(ValidationException.class, () -> service.findById(0));
    }
}
