package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import ua.sumdu.frameworks.catalog.core.error.DataAccessException;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.PersistenceProvider;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.util.ServiceLoader;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real HTTP requests against the app on a free port, with the real storage on in-memory H2. */
class JavalinBookAppTest {

    private static final String JSON_UTF8 = "application/json;charset=utf-8";

    private final HttpClient http = HttpClient.newHttpClient();
    private Javalin app;

    @BeforeEach
    void start() {
        System.setProperty("catalog.db.url", "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        app = JavalinBookApp.create(ServiceLoader.load(PersistenceProvider.class).findFirst().orElseThrow()).start(0);
    }

    @AfterEach
    void stop() {
        app.stop();
        System.clearProperty("catalog.db.url");
    }

    @Test
    void listsBooksWithSearchSortAndPaging() throws Exception {
        HttpResponse<String> r = send("GET", "/books?q=martin&size=3&sort=-year", null);
        assertEquals(200, r.statusCode());
        assertEquals(JSON_UTF8, r.headers().firstValue("Content-Type").orElseThrow().toLowerCase());
        JsonNode body = json(r);
        assertEquals(3, body.get("items").size());
        assertEquals(5, body.get("totalItems").asInt());
        assertEquals("-year", body.get("sort").asText());
    }

    @Test
    void emptyPagingParametersFallBackToDefaults() throws Exception {
        JsonNode body = json(send("GET", "/books?q=&page=&size=&sort=", null));
        assertEquals(1, body.get("page").asInt());
        assertEquals(10, body.get("size").asInt());
        assertEquals("id", body.get("sort").asText());
    }

    @Test
    void showsBookWithComments() throws Exception {
        JsonNode body = json(send("GET", "/books/1", null));
        assertEquals("Clean Code", body.get("title").asText());
        assertEquals(2, body.get("comments").size());
    }

    @Test
    void createsAndDeletesComment() throws Exception {
        HttpResponse<String> created = send("POST", "/books/2/comments", "{\"author\":\"Тарас\",\"text\":\"Корисна книга\"}");
        assertEquals(201, created.statusCode());
        assertEquals("Тарас", json(created).get("author").asText());

        String location = created.headers().firstValue("Location").orElseThrow();
        assertEquals(204, send("DELETE", location, null).statusCode());
        assertError(404, send("DELETE", location, null));
    }

    @Test
    void oldCommentCannotBeDeleted() throws Exception {
        assertError(409, send("DELETE", "/books/1/comments/1", null));
    }

    @ParameterizedTest
    @CsvSource({
            "GET, /books?page=0, 400",
            "GET, /books?page=abc, 400",
            "GET, /books?sort=price, 400",
            "GET, /books/abc, 400",
            "GET, /books/0, 400",
            "GET, /books/999, 404",
            "GET, /nothing, 404",
            "PUT, /books, 405",
    })
    void clientErrorsUseTheCommonFormat(String method, String path, int status) throws Exception {
        assertError(status, send(method, path, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "[]", "not json", "{}", "{\"author\":\"\",\"text\":\"x\"}"})
    void badCommentBodyIs400(String body) throws Exception {
        assertError(400, send("POST", "/books/2/comments", body));
    }

    @Test
    void storageFailureIs500WithoutInternals() throws Exception {
        app.stop();
        app = JavalinBookApp.create(new BrokenStorage()).start(0);
        HttpResponse<String> r = send("GET", "/books", null);
        assertError(500, r);
        assertFalse(r.body().contains("secret"));
    }

    @Test
    void servesTheWebPage() throws Exception {
        HttpResponse<String> r = send("GET", "/", null);
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("Каталог книг"));
    }

    private void assertError(int status, HttpResponse<String> r) throws Exception {
        assertEquals(status, r.statusCode(), r.body());
        assertEquals(JSON_UTF8, r.headers().firstValue("Content-Type").orElseThrow().toLowerCase());
        JsonNode body = json(r);
        assertEquals(status, body.get("status").asInt());
        for (String field : new String[]{"error", "message", "path", "timestamp"}) {
            assertFalse(body.get(field).asText().isBlank(), field);
        }
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + path))
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body))
                .header("Content-Type", "application/json")
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode json(HttpResponse<String> r) throws Exception {
        return new ObjectMapper().readTree(r.body());
    }

    private static final class BrokenStorage implements PersistenceProvider {
        @Override
        public CatalogRepositoryPort catalog() {
            return (CatalogRepositoryPort) java.lang.reflect.Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[]{CatalogRepositoryPort.class},
                    (proxy, method, args) -> {
                        throw new DataAccessException("secret table name", new SQLException("down"));
                    });
        }

        @Override
        public CommentRepositoryPort comments() {
            return null;
        }

        @Override
        public String description() {
            return "broken";
        }
    }
}
