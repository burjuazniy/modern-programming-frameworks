package sumdu.edu.ua.web;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;

import java.util.stream.Collectors;

/** Must be asked before ErrorPageHandler, which would answer the API with an HTML page. */
@RestControllerAdvice(assignableTypes = ApiBooksController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler
    void denied(AccessDeniedException e) {
        throw e;
    }

    @ExceptionHandler
    ResponseEntity<ApiErrors.Body> invalid(ValidationException e, HttpServletRequest req) {
        return client(400, e.getMessage(), req);
    }

    @ExceptionHandler
    ResponseEntity<ApiErrors.Body> invalidFields(MethodArgumentNotValidException e, HttpServletRequest req) {
        return client(400, e.getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage()).sorted().collect(Collectors.joining("; ")), req);
    }

    @ExceptionHandler
    ResponseEntity<ApiErrors.Body> wrongType(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return client(400, e.getName() + " must be an integer", req);
    }

    @ExceptionHandler
    ResponseEntity<ApiErrors.Body> badBody(HttpMessageNotReadableException e, HttpServletRequest req) {
        return client(400, "Body must be a JSON object with fields of the right type", req);
    }

    // Tomcat throws it when a parameter is not valid UTF-8.
    @ExceptionHandler
    ResponseEntity<ApiErrors.Body> badEncoding(InvalidParameterException e, HttpServletRequest req) {
        return client(400, "Parameters must be valid UTF-8", req);
    }

    @ExceptionHandler
    ResponseEntity<ApiErrors.Body> notFound(NotFoundException e, HttpServletRequest req) {
        return client(404, e.getMessage(), req);
    }

    @ExceptionHandler
    ResponseEntity<ApiErrors.Body> other(Exception e, HttpServletRequest req) {
        if (e instanceof ErrorResponse spring && spring.getStatusCode().is4xxClientError()) {
            return client(spring.getStatusCode().value(), spring.getBody().getDetail(), req);
        }
        log.error("Server error 500 on {} {}", req.getMethod(), RequestLogFilter.target(req), e);
        return ResponseEntity.status(500).body(ApiErrors.body(500, "Internal server error", req));
    }

    private static ResponseEntity<ApiErrors.Body> client(int status, String message, HttpServletRequest req) {
        log.warn("Client error {} on {} {}: {}", status, req.getMethod(), RequestLogFilter.target(req), message);
        return ResponseEntity.status(status).body(ApiErrors.body(status, message, req));
    }
}
