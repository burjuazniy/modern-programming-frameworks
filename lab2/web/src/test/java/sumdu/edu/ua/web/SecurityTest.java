package sumdu.edu.ua.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;
import ua.sumdu.frameworks.catalog.core.service.UserService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sumdu.edu.ua.web.PageClient.location;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:security-test;DB_CLOSE_DELAY=-1",
        "catalog.admin.username=" + PageClient.ADMIN,
        "catalog.admin.password=" + PageClient.ADMIN_PASSWORD,
        "catalog.mail.to="
})
@ExtendWith(OutputCaptureExtension.class)
class SecurityTest {

    private static final String USER = "reader";
    private static final String USER_PASSWORD = "reader-password";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepositoryPort users;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private CatalogService catalog;

    @Autowired
    private CommentService comments;

    @Autowired
    private UserService userService;

    private PageClient guest;

    @BeforeEach
    void addReader() {
        guest = new PageClient(port, "uk");
        if (users.findByUsername(USER).isEmpty()) {
            users.addEnabled(USER, encoder.encode(USER_PASSWORD), Role.USER);
            users.addPending("pending", "p@example.com", encoder.encode(USER_PASSWORD), "code",
                    Instant.now().plusSeconds(3600));
        }
    }

    private PageClient reader() throws Exception {
        PageClient client = new PageClient(port, "uk");
        assertTrue(location(client.login(USER, USER_PASSWORD)).endsWith("/books"));
        return client;
    }

    /** "login" means a redirect to the login page. The ids do not exist, so an allowed change answers 404 or 400. */
    @ParameterizedTest
    @CsvSource({
            "GET,  /login,                200,   200, 200",
            "GET,  /register,             200,   200, 200",
            "GET,  /css/style.css,        200,   200, 200",
            "GET,  /403,                  403,   403, 403",
            "GET,  /404,                  404,   404, 404",
            "GET,  /,                     login, 302, 302",
            "GET,  /books,                login, 200, 200",
            "GET,  /books/1,              login, 200, 200",
            "GET,  /users/1/comments,     login, 200, 200",
            "GET,  /info,                 login, 200, 200",
            "GET,  /nothing,              login, 404, 404",
            "GET,  /books/add,            login, 403, 200",
            "POST, /books/add,            login, 403, 200",
            "GET,  /books/1/edit,         login, 403, 200",
            "POST, /books/999/edit,       login, 403, 200",
            "POST, /books/999/delete,     login, 403, 404",
            "POST, /comments,             login, 403, 400",
            "GET,  /comments/999/edit,    login, 403, 404",
            "POST, /comments/999/edit,    login, 403, 404",
            "POST, /comments/delete,      login, 403, 302",
            "GET,  /comments/error,       login, 403, 200",
            "GET,  /users,                login, 403, 200",
            "GET,  /h2-console/,          login, 403, 200",
    })
    void accessMatrix(String method, String path, String forGuest, int forUser, int forAdmin) throws Exception {
        HttpResponse<String> r = guest.send(method, path);
        assertEquals(forGuest, r.statusCode() == 302 && location(r).endsWith("/login") ? "login" : "" + r.statusCode());
        assertEquals(forUser, reader().send(method, path).statusCode());
        assertEquals(forAdmin, PageClient.admin(port, "uk").send(method, path).statusCode());
    }

    @Test
    void refusedActionShowsTheErrorPage() throws Exception {
        assertTrue(reader().post("/books/1/delete").body().contains("Недостатньо прав"));
        assertEquals("Clean Code", catalog.get(1).title());
    }

    @Test
    void wrongPasswordUnknownAndUnconfirmedLookTheSame() throws Exception {
        assertTrue(location(guest.login(USER, "wrong")).endsWith("/login?error"));
        assertTrue(location(guest.login("nobody", USER_PASSWORD)).endsWith("/login?error"));
        assertTrue(location(guest.login("pending", USER_PASSWORD)).endsWith("/login?error"));
        // Users seeded without a password.
        assertTrue(location(guest.login("Олена", "")).endsWith("/login?error"));
        assertTrue(guest.get("/login?error").body().contains("Неправильний логін чи пароль"));
        assertTrue(location(guest.get("/books")).endsWith("/login"));
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        PageClient reader = reader();
        assertTrue(location(reader.post("/logout")).endsWith("/login?logout"));
        assertTrue(reader.get("/login?logout").body().contains("Ви вийшли з системи"));
        assertTrue(location(reader.get("/books")).endsWith("/login"));
    }

    @Test
    void postWithoutCsrfTokenIsRefused() throws Exception {
        HttpResponse<String> r = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString("username=admin&password=admin-password")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(403, r.statusCode());
    }

    @Test
    void pagesShowOnlyWhatTheRoleMayDo() throws Exception {
        String login = guest.get("/login").body();
        assertFalse(login.contains("/logout"));
        assertFalse(login.contains("href=\"/books\""));

        String forUser = reader().get("/books/1").body();
        assertTrue(forUser.contains(">reader</span>"), forUser);
        assertTrue(forUser.contains("action=\"/logout\""));
        String forAdmin = PageClient.admin(port, "uk").get("/books/1").body();
        assertTrue(forAdmin.contains(">admin</span>"));
        for (String control : new String[]{"/books/add", "/books/1/edit", "/books/1/delete", "/comments/1/edit",
                "action=\"/comments/delete\"", "action=\"/comments\"", "href=\"/users\""}) {
            assertFalse(forUser.contains(control), control);
            assertTrue(forAdmin.contains(control), control);
        }
    }

    @Test
    @WithMockUser(roles = "USER")
    void servicesCheckTheRoleThemselves() {
        assertEquals("Clean Code", catalog.get(1).title());
        assertThrows(AccessDeniedException.class, () -> catalog.add("Title", "Author", 2020));
        assertThrows(AccessDeniedException.class, () -> catalog.update(1, "Title", "Author", 2020));
        assertThrows(AccessDeniedException.class, () -> catalog.delete(1));
        assertThrows(AccessDeniedException.class, () -> comments.add(1, USER, "text"));
        assertThrows(AccessDeniedException.class, () -> comments.updateText(1, "text"));
        assertThrows(AccessDeniedException.class, () -> comments.delete(1, 1, Instant.now()));
        assertThrows(AccessDeniedException.class, userService::findAll);
    }

    @Test
    void apiAnswersGuestsAndUsersWithJsonErrors() throws Exception {
        HttpResponse<String> r = api("GET", "/api/books", null, null);
        assertEquals(401, r.statusCode());
        assertTrue(r.headers().firstValue("WWW-Authenticate").orElseThrow().startsWith("Basic"));
        assertTrue(r.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        assertTrue(r.body().contains("\"status\":401"), r.body());
        assertTrue(r.headers().firstValue("Set-Cookie").isEmpty());
        assertEquals(401, api("GET", "/api/books", USER + ":wrong", null).statusCode());

        r = api("GET", "/api/books", USER + ":" + USER_PASSWORD, null);
        assertEquals(403, r.statusCode());
        assertTrue(r.body().contains("\"status\":403"), r.body());
        // The session of the pages does not open the API.
        assertEquals(401, PageClient.admin(port, "uk").get("/api/books").statusCode());
    }

    @Test
    void adminManagesBooksThroughApi() throws Exception {
        String admin = PageClient.ADMIN + ":" + PageClient.ADMIN_PASSWORD;
        assertTrue(api("GET", "/api/books?q=clean", admin, null).body().contains("\"title\":\"Clean Code\""));

        HttpResponse<String> r = api("POST", "/api/books", admin, "{\"title\":\"Кобзар\",\"author\":\"Т\",\"year\":1840}");
        assertEquals(201, r.statusCode(), r.body());
        String book = r.headers().firstValue("Location").orElseThrow();
        r = api("PUT", book, admin, "{\"title\":\"Кобзар 2\",\"author\":\"Т\",\"year\":1841}");
        assertTrue(r.body().contains("\"title\":\"Кобзар 2\""), r.body());
        assertEquals(204, api("DELETE", book, admin, null).statusCode());
        r = api("GET", book, admin, null);
        assertEquals(404, r.statusCode());
        assertTrue(r.body().contains("\"status\":404"), r.body());
        r = api("POST", "/api/books", admin, "{\"title\":\"\"}");
        assertEquals(400, r.statusCode());
        assertTrue(r.body().contains("title"), r.body());
        assertEquals(400, api("POST", "/api/books", admin, "{").statusCode());
        assertEquals(400, api("GET", "/api/books/abc", admin, null).statusCode());
        assertEquals(400, api("GET", "/api/books?q=%CA%EE", admin, null).statusCode());
    }

    @Test
    void apiPathsWithoutControllerMethodAlsoAnswerJson() throws Exception {
        String admin = PageClient.ADMIN + ":" + PageClient.ADMIN_PASSWORD;
        HttpResponse<String> r = api("PATCH", "/api/books", admin, null);
        assertEquals(405, r.statusCode());
        assertTrue(r.body().contains("\"status\":405"), r.body());
        r = api("GET", "/api/nothing", admin, null);
        assertEquals(404, r.statusCode());
        assertTrue(r.body().contains("\"status\":404"), r.body());
    }

    private HttpResponse<String> api(String method, String path, String login, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (login != null) {
            request.header("Authorization", "Basic "
                    + Base64.getEncoder().encodeToString(login.getBytes(StandardCharsets.UTF_8)));
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void loginsAndLogoutsAreLoggedWithoutPasswordsOrCodes(CapturedOutput output) throws Exception {
        PageClient reader = reader();
        reader.post("/logout");
        guest.login("evil\nLogin succeeded: user=admin", "typed-secret");
        guest.get("/confirm?code=secret-code");
        guest.get("/books");
        String log = output.getOut();
        assertTrue(log.contains("Login succeeded: user=reader, roles=[ROLE_USER]"), log);
        assertTrue(log.contains("Logout: user=reader"));
        assertTrue(log.contains("Login failed: user=evil?Login succeeded: user=admin, reason=BadCredentialsException"));
        assertTrue(log.contains("Request GET /confirm from"));
        assertTrue(log.contains("Request GET /books from"));
        assertFalse(log.contains("secret-code"));
        assertFalse(log.contains("typed-secret"));
        assertFalse(log.contains(USER_PASSWORD));
    }

    @Test
    void bcryptTakesNoMoreThan72Bytes() {
        assertTrue(encoder.matches("ї".repeat(36), encoder.encode("ї".repeat(36))));
        assertThrows(IllegalArgumentException.class, () -> encoder.encode("a".repeat(73)));
    }
}
