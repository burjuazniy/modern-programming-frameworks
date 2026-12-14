package ua.sumdu.frameworks.catalog.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.Page;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

/** JSON shapes of the API; core records are mapped here so the domain does not dictate the wire format. */
public final class Json {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private Json() {
    }

    public record CommentView(long id, long bookId, String author, String text, String createdAt) {
        static CommentView of(Comment c) {
            return new CommentView(c.id(), c.bookId(), c.author(), c.text(), c.createdAt().toString());
        }
    }

    public record BookDetails(long id, String title, String author, int year, List<CommentView> comments) {
        static BookDetails of(Book b, List<Comment> comments) {
            return new BookDetails(b.id(), b.title(), b.author(), b.year(),
                    comments.stream().map(CommentView::of).toList());
        }
    }

    public record PageView(List<Book> items, int page, int size, long totalItems, int totalPages,
                           String q, String sort) {
        static PageView of(Page<Book> p, String q, String sort) {
            return new PageView(p.items(), p.page(), p.size(), p.totalItems(), p.totalPages(), q, sort);
        }
    }

    public record ErrorBody(int status, String error, String message, String path, String timestamp) {
        static ErrorBody of(int status, String message, String path) {
            return new ErrorBody(status, reason(status), message, path, Instant.now().toString());
        }
    }

    static void write(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(resp.getOutputStream(), body);
    }

    static String reason(int status) {
        return switch (status) {
            case 400 -> "Bad Request";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 409 -> "Conflict";
            case 500 -> "Internal Server Error";
            default -> "HTTP " + status;
        };
    }
}
