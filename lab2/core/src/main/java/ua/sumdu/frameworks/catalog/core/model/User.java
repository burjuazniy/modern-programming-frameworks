package ua.sumdu.frameworks.catalog.core.model;

import java.util.Objects;

/** The password stays in storage: the domain and the pages never need it. */
public record User(long id, String username, Role role) {

    public User {
        if (id <= 0) {
            throw new IllegalArgumentException("User id must be positive, got " + id);
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("User " + id + " must have a username");
        }
        Objects.requireNonNull(role, "role");
    }
}
