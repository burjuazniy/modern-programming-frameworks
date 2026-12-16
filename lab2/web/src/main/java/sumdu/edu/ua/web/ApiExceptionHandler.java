package sumdu.edu.ua.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;

import java.nio.charset.StandardCharsets;

/** Turns exceptions into the single JSON error format and logs them: WARN for 4xx, ERROR for 5xx. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    // Spring MVC resets Content-Type before an exception handler runs, which drops the charset
    // set by spring.servlet.encoding.force.
    private static final MediaType JSON_UTF8 = new MediaType("application", "json", StandardCharsets.UTF_8);

    @ExceptionHandler
    ResponseEntity<Json.ErrorBody> validation(ValidationException e, HttpServletRequest req) {
        return client(400, e.getMessage(), req);
    }

    @ExceptionHandler
    ResponseEntity<Json.ErrorBody> notFound(NotFoundException e, HttpServletRequest req) {
        return client(404, e.getMessage(), req);
    }

    @ExceptionHandler
    ResponseEntity<Json.ErrorBody> businessRule(BusinessRuleException e, HttpServletRequest req) {
        return client(409, e.getMessage(), req);
    }

    @ExceptionHandler
    ResponseEntity<Json.ErrorBody> wrongType(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return client(400, e.getName() + " must be an integer, got '" + e.getValue() + "'", req);
    }

    @ExceptionHandler
    ResponseEntity<Json.ErrorBody> badBody(HttpMessageNotReadableException e, HttpServletRequest req) {
        return client(400, "Body must be a JSON object with fields of the right type", req);
    }

    @ExceptionHandler
    ResponseEntity<Json.ErrorBody> other(Exception e, HttpServletRequest req) {
        // Spring MVC's own errors (unknown path 404, wrong method 405, media type 415) carry their status.
        if (e instanceof ErrorResponse spring && spring.getStatusCode().is4xxClientError()) {
            return client(spring.getStatusCode().value(), spring.getBody().getDetail(), req);
        }
        log.error("Server error 500 on {} {}", req.getMethod(), RequestLogFilter.target(req), e);
        // The cause stays in the log; clients get no internals.
        return body(500, "Internal server error", req);
    }

    private static ResponseEntity<Json.ErrorBody> client(int status, String message, HttpServletRequest req) {
        log.warn("Client error {} on {} {}: {}", status, req.getMethod(), RequestLogFilter.target(req), message);
        return body(status, message, req);
    }

    private static ResponseEntity<Json.ErrorBody> body(int status, String message, HttpServletRequest req) {
        return ResponseEntity.status(status).contentType(JSON_UTF8)
                .body(Json.ErrorBody.of(status, message, RequestLogFilter.target(req)));
    }
}
