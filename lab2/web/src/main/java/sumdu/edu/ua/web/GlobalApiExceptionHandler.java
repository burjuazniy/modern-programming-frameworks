package sumdu.edu.ua.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ua.sumdu.frameworks.catalog.core.error.BookNotFoundException;
import ua.sumdu.frameworks.catalog.core.error.CommentTooOldException;
import ua.sumdu.frameworks.catalog.core.error.ForbiddenWordException;
import ua.sumdu.frameworks.catalog.core.error.InvalidCommentDeleteException;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;

import java.util.Locale;

/**
 * Answers failed comment requests of programs with {@code {"error": "..."}}; browsers get CommentPageExceptionHandler.
 * Limited to CommentsController: with the wildcard that browsers send, "produces" would match any page request.
 */
@RestControllerAdvice(assignableTypes = CommentsController.class)
@Order(1)
public class GlobalApiExceptionHandler {

    public record ErrorBody(String error) {
    }

    private static final Logger log = LoggerFactory.getLogger(GlobalApiExceptionHandler.class);

    private final MessageSource messages;

    public GlobalApiExceptionHandler(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody invalidDelete(InvalidCommentDeleteException e, HttpServletRequest req, Locale locale) {
        log.warn("Invalid comment delete request, {}: {}", req.getRequestURI(), e.getMessage());
        return body("comment.delete.invalid", locale, e.field());
    }

    @ExceptionHandler(produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody wrongType(MethodArgumentTypeMismatchException e, HttpServletRequest req, Locale locale) {
        log.warn("Parameter {} has a wrong format, {}", e.getName(), req.getRequestURI());
        return body("comment.delete.invalid", locale, e.getName());
    }

    @ExceptionHandler(produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody tooOld(CommentTooOldException e, Locale locale) {
        log.info("Comment delete refused: {}", e.getMessage());
        return body("comment.delete.tooOld", locale);
    }

    @ExceptionHandler(produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody forbiddenWord(ForbiddenWordException e, Locale locale) {
        log.info("Comment refused: {}", e.getMessage());
        return body("comment.forbiddenWord", locale, e.word());
    }

    @ExceptionHandler(produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorBody bookNotFound(BookNotFoundException e, Locale locale) {
        log.warn("Comment request for a missing book: {}", e.getMessage());
        return body("comment.bookNotFound", locale);
    }

    @ExceptionHandler(produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorBody notFound(NotFoundException e, Locale locale) {
        log.warn("Comment request failed: {}", e.getMessage());
        return body("error.404", locale);
    }

    private ErrorBody body(String code, Locale locale, Object... args) {
        return new ErrorBody(messages.getMessage(code, args, locale));
    }
}
