package sumdu.edu.ua.web;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.security.Principal;
import java.time.Instant;

/** Comment forms; HTML forms can send only GET and POST, so the action is part of the path. */
@Controller
@RequestMapping("/comments")
public class CommentsController {

    private static final Logger log = LoggerFactory.getLogger(CommentsController.class);

    private final CommentService comments;
    private final CatalogService catalog;

    public CommentsController(CommentService comments, CatalogService catalog) {
        this.comments = comments;
        this.catalog = catalog;
    }

    @PostMapping
    String add(@RequestParam long bookId, @Valid @ModelAttribute CommentForm commentForm, BindingResult errors,
               Model model, Principal user) {
        if (errors.hasErrors()) {
            model.addAttribute("book", catalog.get(bookId));
            model.addAttribute("comments", comments.list(bookId));
            return "book";
        }
        Comment c = comments.add(bookId, user.getName(), commentForm.getText());
        log.info("Comment created: id={}, bookId={}, userId={}, length={}",
                c.id(), c.book().id(), c.user().id(), c.text().length());
        return "redirect:/books/" + bookId;
    }

    @GetMapping("/{id}/edit")
    String editForm(@PathVariable long id, Model model) {
        Comment comment = comments.get(id);
        CommentForm form = new CommentForm();
        form.setText(comment.text());
        model.addAttribute("comment", comment);
        model.addAttribute("commentForm", form);
        return "comment-form";
    }

    @PostMapping("/{id}/edit")
    String edit(@PathVariable long id, @Valid @ModelAttribute CommentForm commentForm, BindingResult errors,
                Model model) {
        if (errors.hasErrors()) {
            model.addAttribute("comment", comments.get(id));
            return "comment-form";
        }
        Comment c = comments.updateText(id, commentForm.getText());
        log.info("Comment changed: id={}, bookId={}, length={}", c.id(), c.book().id(), c.text().length());
        return "redirect:/books/" + c.book().id();
    }

    /** Missing parameters are let through, so that the service answers for them with its own exception. */
    @PostMapping("/delete")
    String delete(@RequestParam(defaultValue = "0") long bookId, @RequestParam(defaultValue = "0") long commentId,
                  @RequestParam(required = false) Instant createdAt) {
        comments.delete(bookId, commentId, createdAt);
        log.info("Comment deleted: id={}, bookId={}", commentId, bookId);
        return "redirect:/books/" + bookId;
    }

    /** CommentPageExceptionHandler redirects here and passes the message as a flash attribute. */
    @GetMapping("/error")
    String error() {
        return "comment-error";
    }
}
