package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.autoconfigure.DispatcherServletRegistrationBean;
import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.DispatcherServlet;
import tools.jackson.databind.JsonNode;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;

import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sumdu.edu.ua.web.ApiClient.assertError;
import static sumdu.edu.ua.web.ApiClient.json;

/** The whole context on a random port with in-memory H2. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog-app-test;DB_CLOSE_DELAY=-1",
        "catalog.default-page-size=4"
})
class CatalogApplicationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ConfigurableApplicationContext context;

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        return new ApiClient(port).send(method, path, body);
    }

    @Test
    void stereotypeAnnotationsRegisterBeans() {
        assertTrue(context.getBeansWithAnnotation(Repository.class).keySet()
                .containsAll(Set.of("jdbcCatalogRepository", "jdbcCommentRepository")));
        assertTrue(context.getBeansWithAnnotation(Service.class).containsKey("appInfoService"));
        assertTrue(context.getBeansWithAnnotation(Component.class).containsKey("beanReport"));
        assertEquals(1, context.getBeansOfType(CatalogRepositoryPort.class).size());
        assertEquals(1, context.getBeansOfType(CommentRepositoryPort.class).size());
        assertEquals(1, context.getBeansOfType(Clock.class).size());
    }

    @Test
    void commentServiceIsBuiltFromOtherBeans() {
        assertEquals(Set.of("jdbcCommentRepository", "catalogService", "clock", "catalogConfig"),
                Set.of(context.getBeanFactory().getDependenciesForBean("commentService")));
    }

    @Test
    void dispatcherServletIsRegisteredAndWebConfigReplacesBootMvcSetup() {
        assertEquals(1, context.getBeansOfType(DispatcherServlet.class).size());
        assertEquals(Set.of("/"), Set.copyOf(context.getBean(DispatcherServletRegistrationBean.class).getUrlMappings()));
        assertEquals(0, context.getBeanNamesForType(WebMvcAutoConfiguration.class).length);
    }

    @Test
    void infoShowsValuesFromConfiguration() throws Exception {
        JsonNode body = json(send("GET", "/info", null));
        assertEquals("book-catalog", body.get("name").asString());
        assertEquals("Каталог книг", body.get("title").asString());
        assertEquals(4, body.get("defaultPageSize").asInt());
        assertEquals(20, body.get("books").asInt());
    }

    @Test
    void listsBooksWithSearchSortAndPaging() throws Exception {
        HttpResponse<String> r = send("GET", "/books?q=martin&size=3&sort=-year", null);
        assertEquals(200, r.statusCode());
        assertEquals(ApiClient.JSON_UTF8, ApiClient.contentType(r));
        JsonNode body = json(r);
        assertEquals(3, body.get("items").size());
        assertEquals(5, body.get("totalItems").asInt());
        assertEquals("-year", body.get("sort").asString());
    }

    @Test
    void emptyPagingParametersFallBackToConfiguredDefaults() throws Exception {
        JsonNode body = json(send("GET", "/books?q=&page=&size=&sort=", null));
        assertEquals(1, body.get("page").asInt());
        assertEquals(4, body.get("size").asInt());
        assertEquals("id", body.get("sort").asString());
    }

    @Test
    void showsBookWithComments() throws Exception {
        JsonNode body = json(send("GET", "/books/1", null));
        assertEquals("Clean Code", body.get("title").asString());
        assertEquals(2, body.get("comments").size());
    }

    @Test
    void createsReadsUpdatesAndDeletesComment() throws Exception {
        HttpResponse<String> created = send("POST", "/comments",
                "{\"bookId\":2,\"author\":\"Тарас\",\"text\":\"Корисна книга\",\"unknown\":1}");
        assertEquals(201, created.statusCode(), created.body());
        assertEquals("Тарас", json(created).get("author").asString());

        String location = created.headers().firstValue("Location").orElseThrow();
        assertEquals("Корисна книга", json(send("GET", location, null)).get("text").asString());

        HttpResponse<String> changed = send("PATCH", location, "{\"text\":\"Дуже корисна книга\"}");
        assertEquals(200, changed.statusCode(), changed.body());
        JsonNode list = json(send("GET", "/comments?bookId=2", null));
        assertEquals(1, list.size());
        assertEquals("Дуже корисна книга", list.get(0).get("text").asString());

        HttpResponse<String> deleted = send("DELETE", location, null);
        assertEquals(204, deleted.statusCode());
        assertEquals("", deleted.body());
        assertError(404, send("DELETE", location, null));
    }

    @Test
    void oldCommentCannotBeChangedOrDeleted() throws Exception {
        assertError(409, send("PATCH", "/comments/1", "{\"text\":\"x\"}"));
        assertError(409, send("DELETE", "/comments/1", null));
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
            "GET, /comments, 400",
            "GET, /comments?bookId=999, 404",
            "GET, /comments/0, 400",
            "GET, /comments/999, 404",
            "DELETE, /comments/999, 404",
    })
    void clientErrorsUseTheCommonFormat(String method, String path, int status) throws Exception {
        assertError(status, send(method, path, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "[]", "not json", "{}",
            "{\"author\":\"a\",\"text\":\"x\"}", "{\"bookId\":\"two\",\"author\":\"a\",\"text\":\"x\"}",
            "{\"bookId\":2,\"author\":\"\",\"text\":\"x\"}"})
    void badCommentBodyIs400(String body) throws Exception {
        assertError(400, send("POST", "/comments", body));
    }

    @Test
    void servesTheWebPage() throws Exception {
        HttpResponse<String> root = send("GET", "/", null);
        assertEquals(302, root.statusCode());

        HttpResponse<String> r = send("GET", root.headers().firstValue("Location").orElseThrow(), null);
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("Каталог книг"));
    }
}
