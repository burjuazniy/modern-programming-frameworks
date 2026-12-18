package sumdu.edu.ua.web;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import ua.sumdu.frameworks.catalog.core.error.BusinessRuleException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;

/**
 * Turns exceptions into the error page and logs them: WARN for 4xx, ERROR for 5xx.
 * The page shows a localized text chosen by status; exception messages stay in the log.
 */
@ControllerAdvice
public class ErrorPageHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorPageHandler.class);

    // Tomcat throws InvalidParameterException when a parameter is not valid UTF-8.
    @ExceptionHandler({ValidationException.class, MethodArgumentTypeMismatchException.class,
            InvalidParameterException.class})
    ModelAndView badRequest(Exception e, HttpServletRequest req) {
        return client(400, e, req);
    }

    // Left to Spring Security: it sends a guest to the login page and everyone else to /403.
    @ExceptionHandler
    void denied(AccessDeniedException e) {
        throw e;
    }

    @ExceptionHandler
    ModelAndView notFound(NotFoundException e, HttpServletRequest req) {
        return client(404, e, req);
    }

    @ExceptionHandler
    ModelAndView businessRule(BusinessRuleException e, HttpServletRequest req) {
        return client(409, e, req);
    }

    @ExceptionHandler
    Object other(Exception e, HttpServletRequest req) {
        // Spring MVC's own errors (unknown path 404, wrong method 405, missing parameter 400) carry their status.
        if (e instanceof ErrorResponse spring && spring.getStatusCode().is4xxClientError()) {
            int status = spring.getStatusCode().value();
            ModelAndView page = client(status, e, req);
            // An unknown API path or method reaches no API controller, so ApiExceptionHandler does not see it.
            return req.getRequestURI().startsWith("/api/")
                    ? ResponseEntity.status(status).body(ApiErrors.body(status, spring.getBody().getDetail(), req))
                    : page;
        }
        log.error("Server error 500 on {} {}", req.getMethod(), RequestLogFilter.target(req), e);
        return ErrorPagesController.page(500);
    }

    private static ModelAndView client(int status, Exception e, HttpServletRequest req) {
        log.warn("Client error {} on {} {}: {}", status, req.getMethod(), RequestLogFilter.target(req), e.getMessage());
        return ErrorPagesController.page(status);
    }
}
