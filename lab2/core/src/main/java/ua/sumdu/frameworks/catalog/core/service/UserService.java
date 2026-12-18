package ua.sumdu.frameworks.catalog.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;

import java.util.List;

@Transactional
public class UserService {

    private final UserRepositoryPort users;

    public UserService(UserRepositoryPort users) {
        this.users = users;
    }

    @RolesAllowed("ADMIN")
    public List<User> findAll() {
        return users.findAll();
    }

    public User findById(long id) {
        return users.findById(Rules.positive("id", id))
                .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    public User findByUsername(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User " + username + " not found"));
    }
}
