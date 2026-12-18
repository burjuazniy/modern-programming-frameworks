package ua.sumdu.frameworks.catalog.core.model;

import java.util.Objects;

/** What a sign-in needs; kept apart from User so that the password hash never reaches a page. */
public record Account(User user, String passwordHash, boolean enabled) {

    public Account {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(passwordHash, "passwordHash");
    }

    /** Leaves the hash out: a record prints all its fields by default. */
    @Override
    public String toString() {
        return "Account[user=" + user + ", enabled=" + enabled + "]";
    }
}
