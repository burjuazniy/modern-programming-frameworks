package sumdu.edu.ua.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import tools.jackson.databind.json.JsonMapper;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;

import java.io.InputStream;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sumdu.edu.ua.web.PageClient.location;

/** The whole context on a random port with in-memory H2. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog-app-test;DB_CLOSE_DELAY=-1",
        "catalog.default-page-size=4",
        // Keeps the MAIL_* variables of the developer's machine from sending real letters.
        "catalog.mail.to="
})
class CatalogApplicationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ConfigurableApplicationContext context;

    private PageClient uk;
    private PageClient en;

    @BeforeEach
    void openBrowsers() {
        uk = new PageClient(port, "uk-UA,uk;q=0.9,en;q=0.5");
        en = new PageClient(port, "en-US,en;q=0.9");
    }

    @Test
    void stereotypeAnnotationsRegisterBeans() {
        assertTrue(context.getBeansWithAnnotation(Repository.class).keySet()
                .containsAll(Set.of("jpaCatalogStore", "jpaCommentStore", "jpaUserStore")));
        assertTrue(context.getBeansWithAnnotation(Service.class).containsKey("appInfoService"));
        assertTrue(context.getBeansWithAnnotation(Component.class).containsKey("beanReport"));
        assertEquals(1, context.getBeansOfType(CatalogRepositoryPort.class).size());
        assertEquals(1, context.getBeansOfType(CommentRepositoryPort.class).size());
        assertEquals(1, context.getBeansOfType(UserRepositoryPort.class).size());
        assertEquals(1, context.getBeansOfType(Clock.class).size());
    }

    @Test
    void commentServiceIsBuiltFromOtherBeans() {
        assertEquals(Set.of("jpaCommentStore", "catalogService", "userService", "clock", "catalogConfig"),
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
        JsonNode body = new JsonMapper().readTree(uk.get("/info").body());
        assertEquals("book-catalog", body.get("name").asString());
        assertEquals("Каталог книг", body.get("title").asString());
        assertEquals(4, body.get("defaultPageSize").asInt());
    }

    @Test
    void rootLeadsToBooksAndStylesAreServed() throws Exception {
        assertTrue(location(uk.get("/")).endsWith("/books"));
        assertEquals(200, uk.get("/css/style.css").statusCode());
    }

    @Test
    void listsBooksWithSearchSortAndPaging() throws Exception {
        HttpResponse<String> r = uk.get("/books?q=martin&size=3&sort=-year");
        assertEquals(200, r.statusCode());
        assertEquals("text/html;charset=utf-8",
                r.headers().firstValue("Content-Type").orElseThrow().toLowerCase().replace(" ", ""));
        assertContains(r, "Clean Architecture", "Сторінка 1 з 2, знайдено: 5",
                "/books?q=martin&amp;sort=-year&amp;size=3&amp;page=2", "<header>");
        assertFalse(r.body().contains("Немає книг"));
    }

    @Test
    void pageSizeDefaultsToConfiguredValue() throws Exception {
        assertContains(uk.get("/books?q=robert&page=&size=&sort="), "/books/1\"");
        assertEquals(4, uk.get("/books").body().split("href=\"/books/[0-9]").length - 1);
    }

    @Test
    void emptyListShowsMessageInsteadOfTable() throws Exception {
        HttpResponse<String> r = uk.get("/books?q=nosuchbook");
        assertContains(r, "Немає книг");
        assertFalse(r.body().contains("<table"));
        assertContains(en.get("/books?q=nosuchbook"), "No books");
    }

    @Test
    void languageFollowsAcceptLanguage() throws Exception {
        assertContains(uk.get("/books/add"), "lang=\"uk\"", "Нова книга", "Рік видання");
        assertContains(en.get("/books/add"), "lang=\"en\"", "New book", "Year");
        assertContains(new PageClient(port, "de").get("/books/add"), "lang=\"uk\"");
    }

    @Test
    void bothLanguagesHaveTheSameKeys() throws Exception {
        assertEquals(keys("/messages.properties"), keys("/messages_en.properties"));
    }

    @Test
    void addsBookAndShowsItOnce() throws Exception {
        String page = location(uk.post("/books/add", "title", " Кобзар ", "author", "Тарас Шевченко", "year", "1840"));
        assertContains(uk.get(page), "<h2>Кобзар</h2>", "Тарас Шевченко, 1840", "Книгу додано");
        assertFalse(uk.get(page).body().contains("Книгу додано"));
        assertContains(uk.get("/books?q=кобзар"), page);
    }

    @Test
    void invalidBookKeepsInputAndShowsLocalizedErrors() throws Exception {
        HttpResponse<String> r = uk.post("/books/add", "title", "Draft", "author", "", "year", "abc");
        assertEquals(200, r.statusCode());
        assertContains(r, "value=\"Draft\"", "value=\"abc\"", "class=\"invalid\"",
                "Заповніть поле &quot;Автор&quot;", "&quot;Рік видання&quot;: введіть ціле число");
        assertContains(en.post("/books/add", "title", "", "author", "a".repeat(201), "year", "999"),
                "Fill in the &quot;Title&quot; field", "&quot;Author&quot;: at most 200 characters",
                "&quot;Year&quot;: at least 1000");
        assertContains(uk.get("/books?q=draft"), "Немає книг");
    }

    @Test
    void userTextIsEscaped() throws Exception {
        String page = location(uk.post("/books/add", "title", "<script>x</script>", "author", "a", "year", "2000"));
        HttpResponse<String> r = uk.get(page);
        assertContains(r, "&lt;script&gt;x&lt;/script&gt;");
        assertFalse(r.body().contains("<script>"));
    }

    @Test
    void createsChangesAndDeletesComment() throws Exception {
        assertTrue(location(uk.post("/comments", "bookId", "2", "author", "Тарас", "text", "Корисна книга"))
                .endsWith("/books/2"));
        HttpResponse<String> book = uk.get("/books/2");
        assertContains(book, "Тарас", "Корисна книга");
        Matcher m = Pattern.compile("/comments/(\\d+)/edit").matcher(book.body());
        assertTrue(m.find());
        String comment = "/comments/" + m.group(1);

        assertContains(uk.get(comment + "/edit"), "Корисна книга</textarea>");
        assertContains(uk.post(comment + "/edit", "text", " "), "Заповніть поле &quot;Відгук&quot;");
        location(uk.post(comment + "/edit", "text", "Дуже корисна"));
        assertContains(uk.get("/books/2"), "Дуже корисна");

        location(uk.post(comment + "/delete"));
        assertContains(uk.get("/books/2"), "Відгуків ще немає");
        assertError(404, uk.post(comment + "/delete"), "не знайдено");
    }

    @Test
    void commentAuthorLeadsToTheirCommentsPage() throws Exception {
        assertTrue(location(uk.post("/comments", "bookId", "3", "author", "Тарас", "text", "Перший відгук"))
                .endsWith("/books/3"));
        Matcher m = Pattern.compile("href=\"(/users/(\\d+)/comments)\">Тарас</a>").matcher(uk.get("/books/3").body());
        assertTrue(m.find());
        location(uk.post("/comments", "bookId", "5", "author", "Тарас", "text", "Другий відгук"));

        HttpResponse<String> page = uk.get(m.group(1));
        assertEquals(200, page.statusCode());
        assertContains(page, "Відгуки користувача Тарас", "Перший відгук", "Другий відгук",
                "Книга:</span> <a href=\"/books/3\">Effective Java</a>", "href=\"/books/5\">The Pragmatic Programmer</a>");
        assertTrue(page.body().indexOf("Другий відгук") < page.body().indexOf("Перший відгук"));
        assertContains(en.get(m.group(1)), "Comments by Тарас");
        assertContains(uk.get("/users"), "href=\"" + m.group(1) + "\">Тарас</a>", "Олена");
    }

    @Test
    void userWithoutCommentsHasEmptyPage() throws Exception {
        location(uk.post("/comments", "bookId", "4", "author", "Марія", "text", "Тимчасовий"));
        Matcher m = Pattern.compile("/users/(\\d+)/comments\">Марія").matcher(uk.get("/books/4").body());
        assertTrue(m.find());
        Matcher edit = Pattern.compile("/comments/(\\d+)/edit").matcher(uk.get("/books/4").body());
        assertTrue(edit.find());
        location(uk.post("/comments/" + edit.group(1) + "/delete"));
        assertContains(uk.get("/users/" + m.group(1) + "/comments"), "Відгуків ще немає");
    }

    @Test
    void deletingBookDeletesItsComments() throws Exception {
        String page = location(uk.post("/books/add", "title", "Тимчасова", "author", "Автор", "year", "2001"));
        String id = page.substring(page.lastIndexOf('/') + 1);
        location(uk.post("/comments", "bookId", id, "author", "Олена", "text", "Зникне разом з книгою"));
        assertContains(uk.get("/users/1/comments"), "Зникне разом з книгою");

        assertTrue(location(uk.post("/books/" + id + "/delete")).endsWith("/books"));
        assertContains(uk.get("/books"), "Книгу &quot;Тимчасова&quot; видалено");
        assertError(404, uk.get(page), "не знайдено");
        assertFalse(uk.get("/users/1/comments").body().contains("Зникне разом з книгою"));
        assertError(404, uk.post("/books/" + id + "/delete"), "не знайдено");
    }

    @Test
    void h2ConsoleIsServed() throws Exception {
        assertEquals(200, uk.get("/h2-console/").statusCode());
    }

    @Test
    void invalidCommentKeepsBookPage() throws Exception {
        assertContains(uk.post("/comments", "bookId", "1", "author", "", "text", "Чернетка"),
                "<h2>Clean Code</h2>", "Andrii", "Заповніть поле &quot;Ваше ім&#39;я&quot;", "Чернетка</textarea>");
    }

    @Test
    void oldCommentCannotBeChangedOrDeleted() throws Exception {
        assertError(409, uk.post("/comments/1/edit", "text", "x"), "старший за 24 години");
        assertError(409, en.post("/comments/1/delete"), "older than 24 hours");
    }

    @ParameterizedTest
    @CsvSource({
            "GET, /books?page=0, 400",
            "GET, /books?page=abc, 400",
            "GET, /books?sort=price, 400",
            "GET, /books?q=%CA%EE, 400",
            "GET, /books/abc, 400",
            "GET, /books/0, 400",
            "GET, /books/999, 404",
            "GET, /comments/999/edit, 404",
            "GET, /users/999/comments, 404",
            "GET, /users/abc/comments, 400",
            "GET, /nothing, 404",
            "PUT, /books, 405",
            "POST, /comments, 400",
    })
    void clientErrorsShowTheErrorPage(String method, String path, int status) throws Exception {
        assertError(status, uk.send(method, path), "До списку книг");
        assertError(status, en.send(method, path), "Back to the books");
    }

    private static void assertError(int status, HttpResponse<String> r, String text) {
        assertEquals(status, r.statusCode(), r.body());
        assertContains(r, " " + status + "</h2>", text);
    }

    private static void assertContains(HttpResponse<String> r, String... parts) {
        for (String part : parts) {
            assertTrue(r.body().contains(part), () -> "No [" + part + "] in:\n" + r.body());
        }
    }

    private static Set<Object> keys(String resource) throws Exception {
        Properties p = new Properties();
        try (InputStream in = CatalogApplicationTest.class.getResourceAsStream(resource)) {
            p.load(in);
        }
        return p.keySet();
    }
}
