package ua.sumdu.frameworks.catalog.core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.sumdu.frameworks.catalog.core.error.UsernameTakenException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.model.Role;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountServiceTest {

    private InMemoryPorts.Users users;
    private AccountService service;
    private Instant now = Instant.parse("2026-12-18T12:00:00Z");
    private String sentTo;
    private String sentCode;

    @BeforeEach
    void setUp() {
        users = new InMemoryPorts.Users();
        Clock clock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now;
            }
        };
        service = new AccountService(users, p -> "hash of " + p, (name, email, code) -> {
            sentTo = email;
            sentCode = code;
        }, clock);
    }

    @Test
    void newAccountIsDisabledUserWithHashedPasswordUntilConfirmed() {
        service.register(" taras ", " taras@example.com ", "password1");
        Account account = service.findAccount("taras").orElseThrow();
        assertEquals(Role.USER, account.user().role());
        assertEquals("hash of password1", account.passwordHash());
        assertFalse(account.enabled());
        assertEquals("taras@example.com", sentTo);
        assertNotEquals(sentCode, users.pending.get("taras").codeHash());

        assertEquals("taras", service.confirm(sentCode).orElseThrow().username());
        assertTrue(service.findAccount("taras").orElseThrow().enabled());
    }

    @Test
    void codeWorksOnceAndOnlyWithin24Hours() {
        service.register("taras", "taras@example.com", "password1");
        assertTrue(service.confirm("wrong").isEmpty());
        assertTrue(service.confirm(sentCode).isPresent());
        assertTrue(service.confirm(sentCode).isEmpty());

        service.register("ivan", "ivan@example.com", "password1");
        now = now.plus(Duration.ofHours(24));
        assertTrue(service.confirm(sentCode).isEmpty());
    }

    @Test
    void usernameIsUniqueButFreedWhenNeverConfirmed() {
        assertThrows(UsernameTakenException.class, () -> service.register("Olena", "o@example.com", "password1"));
        service.register("taras", "taras@example.com", "password1");
        assertThrows(UsernameTakenException.class, () -> service.register("taras", "x@example.com", "password1"));
        now = now.plus(Duration.ofHours(24));
        service.register("taras", "x@example.com", "password2");
        assertEquals("hash of password2", service.findAccount("taras").orElseThrow().passwordHash());
    }

    @Test
    void passwordLengthIsCheckedInBytes() {
        assertThrows(ValidationException.class, () -> service.register("taras", "t@example.com", "1234567"));
        assertThrows(ValidationException.class, () -> service.register("taras", "t@example.com", null));
        assertThrows(ValidationException.class, () -> service.register("taras", "t@example.com", "a".repeat(73)));
        assertThrows(ValidationException.class, () -> service.register("taras", "t@example.com", "ї".repeat(37)));
        service.register("taras", "t@example.com", "ї".repeat(36));
    }

    @Test
    void firstAdminIsAddedOnlyOnce() {
        assertFalse(service.hasAdmin());
        assertEquals(Role.ADMIN, service.addFirstAdmin("admin", "password1").role());
        assertTrue(service.hasAdmin());
        assertThrows(IllegalStateException.class, () -> service.addFirstAdmin("other", "password1"));
    }

    @Test
    void accountTextHasNoHash() {
        service.register("taras", "t@example.com", "password1");
        assertFalse(service.findAccount("taras").orElseThrow().toString().contains("hash of"));
    }
}
