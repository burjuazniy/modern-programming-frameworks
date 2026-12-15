package sumdu.edu.ua.web;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Sends real HTTP requests to the application under test. */
record ApiClient(int port) {

    static final String JSON_UTF8 = "application/json;charset=utf-8";

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body))
                .header("Content-Type", "application/json")
                .build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    static JsonNode json(HttpResponse<String> r) {
        return new JsonMapper().readTree(r.body());
    }

    static String contentType(HttpResponse<String> r) {
        return r.headers().firstValue("Content-Type").orElseThrow().toLowerCase();
    }

    static void assertError(int status, HttpResponse<String> r) {
        assertEquals(status, r.statusCode(), r.body());
        assertEquals(JSON_UTF8, contentType(r));
        JsonNode body = json(r);
        assertEquals(status, body.get("status").asInt());
        for (String field : new String[]{"error", "message", "path", "timestamp"}) {
            assertFalse(body.get(field).asString().isBlank(), field);
        }
    }
}
