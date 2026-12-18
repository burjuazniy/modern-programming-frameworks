package sumdu.edu.ua.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Spring Boot registers every Filter bean in the embedded server by itself. The order puts this one before
 * Spring Security, so requests that it refuses are logged too.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        log.info("Request {} {} from {}", req.getMethod(), target(req), req.getRemoteAddr());
        chain.doFilter(req, resp);
    }

    static String target(HttpServletRequest req) {
        if (req.getRequestURI().endsWith("/confirm")) {
            // The query holds a code that confirms an account.
            return req.getRequestURI();
        }
        return req.getQueryString() == null ? req.getRequestURI() : req.getRequestURI() + "?" + req.getQueryString();
    }
}
