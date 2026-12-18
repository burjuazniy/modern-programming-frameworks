package sumdu.edu.ua.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;

/** The single JSON error format of the API, also for requests that security stops before any controller. */
@Component
public class ApiErrors {

    public record Body(int status, String error, String message, String path, String timestamp) {
    }

    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    private final JsonMapper json;

    public ApiErrors(JsonMapper json) {
        this.json = json;
    }

    static Body body(int status, String message, HttpServletRequest req) {
        return new Body(status, HttpStatus.valueOf(status).getReasonPhrase(), message, req.getRequestURI(),
                Instant.now().toString());
    }

    void unauthorized(HttpServletRequest req, HttpServletResponse resp, Exception e) throws IOException {
        resp.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"catalog\", charset=\"UTF-8\"");
        write(401, "Sign in with HTTP Basic to use the API", req, resp);
    }

    void forbidden(HttpServletRequest req, HttpServletResponse resp, Exception e) throws IOException {
        write(403, "The API is open to administrators only", req, resp);
    }

    private void write(int status, String message, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        log.warn("API error {}: user={}, {} {}", status, req.getRemoteUser(), req.getMethod(), req.getRequestURI());
        resp.setStatus(status);
        resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
        resp.getOutputStream().write(json.writeValueAsBytes(body(status, message, req)));
    }
}
