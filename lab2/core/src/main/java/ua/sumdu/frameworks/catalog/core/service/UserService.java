package ua.sumdu.frameworks.catalog.core.service;

import jakarta.transaction.Transactional;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;

import java.util.List;

@Transactional
public class UserService {

    public static final int MAX_USERNAME = 64;

    private final UserRepositoryPort users;

    public UserService(UserRepositoryPort users) {
        this.users = users;
    }

    public List<User> findAll() {
        return users.findAll();
    }

    public User findById(long id) {
        return users.findById(Rules.positive("id", id))
                .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    /** Commenters have no sign-in yet, so a new name becomes a new user with the USER role. */
    public User findOrCreate(String username) {
        String name = Rules.required("username", username, MAX_USERNAME);
        return users.findByUsername(name).orElseGet(() -> users.add(name, Role.USER));
    }
}
