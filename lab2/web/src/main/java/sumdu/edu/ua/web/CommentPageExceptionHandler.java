package sumdu.edu.ua.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.sumdu.frameworks.catalog.core.error.CommentTooOldException;
import ua.sumdu.frameworks.catalog.core.error.ForbiddenWordException;
import ua.sumdu.frameworks.catalog.core.error.InvalidCommentDeleteException;

import java.util.Locale;

/** Takes a browser from a refused comment form to a page with the reason; other errors are left to ErrorPageHandler. */
@ControllerAdvice(assignableTypes = CommentsController.class)
@Order(2)
public class CommentPageExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(CommentPageExceptionHandler.class);

    private final MessageSource messages;

    public CommentPageExceptionHandler(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(produces = MediaType.TEXT_HTML_VALUE)
    String invalidDelete(InvalidCommentDeleteException e, RedirectAttributes redirect, Locale locale) {
        return errorPage(e, redirect, messages.getMessage("comment.delete.invalid", new Object[]{e.field()}, locale));
    }

    @ExceptionHandler(produces = MediaType.TEXT_HTML_VALUE)
    String tooOld(CommentTooOldException e, RedirectAttributes redirect, Locale locale) {
        return errorPage(e, redirect, messages.getMessage("comment.delete.tooOld", null, locale));
    }

    @ExceptionHandler(produces = MediaType.TEXT_HTML_VALUE)
    String forbiddenWord(ForbiddenWordException e, RedirectAttributes redirect, Locale locale) {
        return errorPage(e, redirect, messages.getMessage("comment.forbiddenWord", new Object[]{e.word()}, locale));
    }

    private static String errorPage(Exception e, RedirectAttributes redirect, String message) {
        log.info("Comment action refused, showing the error page: {}", e.getMessage());
        redirect.addFlashAttribute("message", message);
        return "redirect:/comments/error";
    }
}
