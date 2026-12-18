package ua.sumdu.frameworks.catalog.core.port;

import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserRepositoryPort {

    /** Ordered by username. */
    List<User> findAll();

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    /** Empty also for a user without a password: such a user cannot sign in. */
    Optional<Account> findAccount(String username);

    boolean existsEnabled(Role role);

    User addEnabled(String username, String passwordHash, Role role);

    /** Adds a USER who cannot sign in until {@link #enable} gets the same code hash. */
    User addPending(String username, String email, String passwordHash, String codeHash, Instant expiresAt);

    /** Enables the account and forgets the code; empty when the code is unknown or has expired. */
    Optional<User> enable(String codeHash, Instant now);

    /** Frees the usernames of registrations that were never confirmed. */
    void deleteExpiredPending(Instant now);
}
