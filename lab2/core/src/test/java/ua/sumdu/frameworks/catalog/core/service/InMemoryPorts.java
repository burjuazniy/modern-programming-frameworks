package ua.sumdu.frameworks.catalog.core.service;

import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Test doubles for the ports: the services are tested without any database. */
class InMemoryPorts {

    static class Books implements CatalogRepositoryPort {
        final List<Book> books = new ArrayList<>(List.of(
                new Book(1, "Clean Code", "Robert C. Martin", 2008),
                new Book(2, "Refactoring", "Martin Fowler", 2018)));
        long nextId = 3;
        String lastQuery;

        @Override
        public Page<Book> search(String query, PageRequest request) {
            lastQuery = query;
            return new Page<>(books, request.page(), request.size(), books.size());
        }

        @Override
        public Optional<Book> findById(long id) {
            return books.stream().filter(b -> b.id() == id).findFirst();
        }

        @Override
        public Book add(String title, String author, int year) {
            Book b = new Book(nextId++, title, author, year);
            books.add(b);
            return b;
        }

        @Override
        public Optional<Book> update(long id, String title, String author, int year) {
            books.replaceAll(b -> b.id() == id ? new Book(id, title, author, year) : b);
            return findById(id);
        }

        @Override
        public boolean delete(long id) {
            return books.removeIf(b -> b.id() == id);
        }
    }

    static class Users implements UserRepositoryPort {
        record Pending(String codeHash, Instant expiresAt) {
        }

        final List<User> users = new ArrayList<>(List.of(new User(1, "Olena", Role.USER)));
        final Map<String, String> hashes = new HashMap<>();
        final Map<String, Pending> pending = new HashMap<>();
        long nextId = 2;

        @Override
        public List<User> findAll() {
            return users.stream().sorted(Comparator.comparing(User::username)).toList();
        }

        @Override
        public Optional<User> findById(long id) {
            return users.stream().filter(u -> u.id() == id).findFirst();
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return users.stream().filter(u -> u.username().equals(username)).findFirst();
        }

        @Override
        public Optional<Account> findAccount(String username) {
            return findByUsername(username).filter(u -> hashes.containsKey(username))
                    .map(u -> new Account(u, hashes.get(username), !pending.containsKey(username)));
        }

        @Override
        public boolean existsEnabled(Role role) {
            return users.stream().anyMatch(u -> u.role() == role && !pending.containsKey(u.username()));
        }

        @Override
        public User addEnabled(String username, String passwordHash, Role role) {
            User u = new User(nextId++, username, role);
            users.add(u);
            hashes.put(username, passwordHash);
            return u;
        }

        @Override
        public User addPending(String username, String email, String passwordHash, String codeHash, Instant expiresAt) {
            pending.put(username, new Pending(codeHash, expiresAt));
            return addEnabled(username, passwordHash, Role.USER);
        }

        @Override
        public Optional<User> enable(String codeHash, Instant now) {
            Optional<User> user = users.stream().filter(u -> {
                Pending p = pending.get(u.username());
                return p != null && p.codeHash().equals(codeHash) && p.expiresAt().isAfter(now);
            }).findFirst();
            user.ifPresent(u -> pending.remove(u.username()));
            return user;
        }

        @Override
        public void deleteExpiredPending(Instant now) {
            pending.entrySet().removeIf(e -> !e.getValue().expiresAt().isAfter(now)
                    && users.removeIf(u -> u.username().equals(e.getKey())));
        }
    }

    static class Comments implements CommentRepositoryPort {
        final List<Comment> comments = new ArrayList<>();
        final Books books;
        final Users users;
        long nextId = 1;

        Comments(Books books, Users users) {
            this.books = books;
            this.users = users;
        }

        @Override
        public List<Comment> findByBook(long bookId) {
            return newestFirst(c -> c.book().id() == bookId);
        }

        @Override
        public List<Comment> findByUser(long userId) {
            return newestFirst(c -> c.user().id() == userId);
        }

        @Override
        public Optional<Comment> findById(long id) {
            return comments.stream().filter(c -> c.id() == id).findFirst();
        }

        @Override
        public Comment add(long bookId, long userId, String text, Instant createdAt) {
            Comment c = new Comment(nextId++, books.findById(bookId).orElseThrow(),
                    users.findById(userId).orElseThrow(), text, createdAt);
            comments.add(c);
            return c;
        }

        @Override
        public boolean updateText(long id, String text) {
            comments.replaceAll(c -> c.id() == id
                    ? new Comment(id, c.book(), c.user(), text, c.createdAt()) : c);
            return findById(id).isPresent();
        }

        @Override
        public boolean delete(long bookId, long commentId) {
            return comments.removeIf(c -> c.id() == commentId && c.book().id() == bookId);
        }

        private List<Comment> newestFirst(Predicate<Comment> filter) {
            return comments.stream().filter(filter)
                    .sorted(Comparator.comparing(Comment::createdAt).reversed()).toList();
        }
    }
}
