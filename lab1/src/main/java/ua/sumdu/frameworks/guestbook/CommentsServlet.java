package ua.sumdu.frameworks.guestbook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/comments")
public class CommentsServlet extends HttpServlet {

    static final int AUTHOR_MAX = 64;
    static final int TEXT_MAX = 1000;

    private static final Logger log = LoggerFactory.getLogger(CommentsServlet.class);

    private final ObjectMapper mapper = new ObjectMapper();
    private CommentDao dao;

    @Override
    public void init() {
        DataSource ds = (DataSource) getServletContext().getAttribute(AppInit.DATA_SOURCE_ATTR);
        dao = new CommentDao(ds);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            writeJson(resp, HttpServletResponse.SC_OK, dao.findAllNewestFirst());
        } catch (SQLException e) {
            log.error("Failed to read comments", e);
            writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, Map.of("error", "Database error"));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String author;
        String text;
        String contentType = req.getContentType();
        if (contentType != null && contentType.startsWith("application/json")) {
            JsonNode body;
            try {
                body = mapper.readTree(req.getInputStream());
            } catch (IOException e) {
                writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", "Malformed JSON"));
                return;
            }
            author = body == null ? null : body.path("author").asText(null);
            text = body == null ? null : body.path("text").asText(null);
        } else {
            // Must be set before the first getParameter() call, otherwise Cyrillic arrives garbled.
            req.setCharacterEncoding("UTF-8");
            author = req.getParameter("author");
            text = req.getParameter("text");
        }

        author = author == null ? "" : author.strip();
        text = text == null ? "" : text.strip();

        String error = validate(author, text);
        if (error != null) {
            writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", error));
            return;
        }

        try {
            long id = dao.insert(author, text);
            log.info("New comment: id={}, author={}, length={}", id, author, text.length());
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
        } catch (SQLException e) {
            log.error("Failed to save comment", e);
            writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, Map.of("error", "Database error"));
        }
    }

    static String validate(String author, String text) {
        if (author.isEmpty()) return "author is required";
        if (author.length() > AUTHOR_MAX) return "author must be at most " + AUTHOR_MAX + " characters";
        if (text.isEmpty()) return "text is required";
        if (text.length() > TEXT_MAX) return "text must be at most " + TEXT_MAX + " characters";
        return null;
    }

    private void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        mapper.writeValue(resp.getOutputStream(), body);
    }
}
