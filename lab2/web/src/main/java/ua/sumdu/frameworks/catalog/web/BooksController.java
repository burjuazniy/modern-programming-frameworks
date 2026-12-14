package ua.sumdu.frameworks.catalog.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * GET    /books?q=&page=&size=&sort=
 * GET    /books/{id}
 * GET    /books/{id}/comments
 * POST   /books/{id}/comments            body {"author": "...", "text": "..."}
 * DELETE /books/{id}/comments/{commentId}
 */
public class BooksController extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private final transient CatalogService catalog;
    private final transient CommentService comments;

    public BooksController(CatalogService catalog, CommentService comments) {
        this.catalog = catalog;
        this.comments = comments;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // Must be set before the first getParameter() call, otherwise Cyrillic arrives garbled.
        req.setCharacterEncoding("UTF-8");
        try {
            route(req, resp);
        } catch (ValidationException e) {
            clientError(req, resp, 400, e.getMessage());
        } catch (NotFoundException e) {
            clientError(req, resp, 404, e.getMessage());
        } catch (BusinessRuleException e) {
            clientError(req, resp, 409, e.getMessage());
        } catch (ApiException e) {
            clientError(req, resp, e.status(), e.getMessage());
        } catch (RuntimeException e) {
            log.error("Server error 500 on {} {}", req.getMethod(), target(req), e);
            // The cause stays in the log; clients get no internals.
            Json.write(resp, 500, Json.ErrorBody.of(500, "Internal server error", target(req)));
        }
    }

    private void route(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<String> path = segments(req.getPathInfo());
        String method = req.getMethod();
        if (path.isEmpty()) {
            requireMethod(method, "GET");
            listBooks(req, resp);
        } else if (path.size() == 1) {
            requireMethod(method, "GET");
            showBook(resp, id(path.get(0), "book id"));
        } else if (path.size() == 2 && path.get(1).equals("comments")) {
            long bookId = id(path.get(0), "book id");
            if (method.equals("POST")) {
                addComment(req, resp, bookId);
            } else {
                requireMethod(method, "GET");
                Json.write(resp, 200, comments.list(bookId).stream().map(Json.CommentView::of).toList());
            }
        } else if (path.size() == 3 && path.get(1).equals("comments")) {
            requireMethod(method, "DELETE");
            deleteComment(resp, id(path.get(0), "book id"), id(path.get(2), "comment id"));
        } else {
            throw new ApiException(404, "No such resource");
        }
    }

    private void listBooks(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String q = req.getParameter("q");
        int page = intParam(req, "page", 1);
        int size = intParam(req, "size", PageRequest.DEFAULT_SIZE);
        String sort = req.getParameter("sort") == null ? "id" : req.getParameter("sort");
        PageRequest request = new PageRequest(page, size, PageRequest.Sort.parse(sort));
        Json.write(resp, 200, Json.PageView.of(catalog.search(q, request), q, request.sort().toString()));
    }

    private void showBook(HttpServletResponse resp, long id) throws IOException {
        Book book = catalog.get(id);
        Json.write(resp, 200, Json.BookDetails.of(book, comments.list(id)));
    }

    private void addComment(HttpServletRequest req, HttpServletResponse resp, long bookId) throws IOException {
        JsonNode body;
        try {
            body = Json.MAPPER.readTree(req.getInputStream());
        } catch (JsonProcessingException e) {
            throw new ApiException(400, "Body must be a JSON object with author and text");
        }
        if (body == null || !body.isObject()) {
            throw new ApiException(400, "Body must be a JSON object with author and text");
        }
        Comment c = comments.add(bookId, text(body, "author"), text(body, "text"));
        log.info("Comment created: id={}, bookId={}, author={}, length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        resp.setHeader("Location", "/books/" + bookId + "/comments/" + c.id());
        Json.write(resp, 201, Json.CommentView.of(c));
    }

    private void deleteComment(HttpServletResponse resp, long bookId, long commentId) {
        Comment c = comments.delete(bookId, commentId);
        log.info("Comment deleted: id={}, bookId={}, author={}, createdAt={}",
                c.id(), c.bookId(), c.author(), c.createdAt());
        resp.setStatus(204);
    }

    private static void clientError(HttpServletRequest req, HttpServletResponse resp, int status, String message)
            throws IOException {
        log.warn("Client error {} on {} {}: {}", status, req.getMethod(), target(req), message);
        Json.write(resp, status, Json.ErrorBody.of(status, message, target(req)));
    }

    private static void requireMethod(String actual, String allowed) {
        if (!actual.equals(allowed)) {
            throw new ApiException(405, "Method " + actual + " is not allowed here, use " + allowed);
        }
    }

    private static List<String> segments(String pathInfo) {
        if (pathInfo == null) {
            return List.of();
        }
        return Arrays.stream(pathInfo.split("/")).filter(s -> !s.isEmpty()).toList();
    }

    private static long id(String raw, String what) {
        try {
            long id = Long.parseLong(raw);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new ApiException(400, what + " must be a positive integer, got '" + raw + "'");
    }

    private static int intParam(HttpServletRequest req, String name, int fallback) {
        String raw = req.getParameter(name);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.strip());
        } catch (NumberFormatException e) {
            throw new ValidationException(name + " must be an integer, got '" + raw + "'");
        }
    }

    private static String text(JsonNode body, String field) {
        JsonNode node = body.get(field);
        return node == null || node.isNull() ? null : node.asText();
    }

    private static String target(HttpServletRequest req) {
        return req.getQueryString() == null ? req.getRequestURI() : req.getRequestURI() + "?" + req.getQueryString();
    }
}
