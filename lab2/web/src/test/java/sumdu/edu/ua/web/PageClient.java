package sumdu.edu.ua.web;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A minimal browser: real HTTP requests, form posts, cookies and a preferred language; redirects are not followed.
 * Like a real page, it sends the CSRF token of its session with every post.
 */
class PageClient {

    static final String ADMIN = "admin";
    static final String ADMIN_PASSWORD = "admin-password";

    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    private final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    private final URI base;
    private final String language;

    PageClient(int port, String language) {
        this.base = URI.create("http://localhost:" + port);
        this.language = language;
    }

    static PageClient admin(int port, String language) throws Exception {
        PageClient client = new PageClient(port, language);
        assertTrue(location(client.login(ADMIN, ADMIN_PASSWORD)).endsWith("/books"));
        return client;
    }

    HttpResponse<String> login(String username, String password) throws Exception {
        return post("/login", "username", username, "password", password);
    }

    HttpResponse<String> get(String path) throws Exception {
        return send(request(path).GET());
    }

    /** Fields are name, value, name, value... */
    HttpResponse<String> post(String path, String... fields) throws Exception {
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < fields.length; i += 2) {
            body.append(body.isEmpty() ? "" : "&").append(fields[i]).append('=')
                    .append(URLEncoder.encode(fields[i + 1], StandardCharsets.UTF_8));
        }
        return send(request(path).header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-CSRF-TOKEN", csrfToken()).POST(HttpRequest.BodyPublishers.ofString(body.toString())));
    }

    HttpResponse<String> send(String method, String path) throws Exception {
        return send(request(path).header("X-CSRF-TOKEN", csrfToken())
                .method(method, HttpRequest.BodyPublishers.noBody()));
    }

    private String csrfToken() throws Exception {
        Matcher m = CSRF.matcher(get("/login").body());
        assertTrue(m.find());
        return m.group(1);
    }

    static String location(HttpResponse<String> r) {
        assertEquals(302, r.statusCode(), r.body());
        return r.headers().firstValue("Location").orElseThrow();
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(base.resolve(path)).header("Accept-Language", language)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
