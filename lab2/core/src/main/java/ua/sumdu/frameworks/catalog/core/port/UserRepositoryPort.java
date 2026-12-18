package ua.sumdu.frameworks.catalog.core.port;

import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepositoryPort {

    /** Ordered by username. */
    List<User> findAll();

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    User add(String username, Role role);
}
