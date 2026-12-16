package ua.sumdu.frameworks.catalog.core.service;

import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.Page;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Test doubles for the ports: the services are tested without any database. */
class InMemoryPorts {

    static class Books implements CatalogRepositoryPort {
        final List<Book> books = new ArrayList<>(List.of(
                new Book(1, "Clean Code", "Robert C. Martin", 2008),
                new Book(2, "Refactoring", "Martin Fowler", 2018)));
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
            Book b = new Book(books.size() + 1, title, author, year);
            books.add(b);
            return b;
        }
    }

    static class Comments implements CommentRepositoryPort {
        final List<Comment> comments = new ArrayList<>();
        long nextId = 1;

        @Override
        public List<Comment> findByBook(long bookId) {
            return comments.stream().filter(c -> c.bookId() == bookId)
                    .sorted(Comparator.comparing(Comment::createdAt).reversed()).toList();
        }

        @Override
        public Optional<Comment> findById(long id) {
            return comments.stream().filter(c -> c.id() == id).findFirst();
        }

        @Override
        public Comment add(long bookId, String author, String text, Instant createdAt) {
            Comment c = new Comment(nextId++, bookId, author, text, createdAt);
            comments.add(c);
            return c;
        }

        @Override
        public boolean updateText(long id, String text) {
            comments.replaceAll(c -> c.id() == id
                    ? new Comment(id, c.bookId(), c.author(), text, c.createdAt()) : c);
            return findById(id).isPresent();
        }

        @Override
        public boolean delete(long id) {
            return comments.removeIf(c -> c.id() == id);
        }
    }
}
