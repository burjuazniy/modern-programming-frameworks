package sumdu.edu.ua.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/comments")
public class CommentsController {

    private static final Logger log = LoggerFactory.getLogger(CommentsController.class);

    private final CommentService comments;

    public CommentsController(CommentService comments) {
        this.comments = comments;
    }

    @GetMapping
    List<Json.CommentView> list(@RequestParam long bookId) {
        return comments.list(bookId).stream().map(Json.CommentView::of).toList();
    }

    @GetMapping("/{id}")
    Json.CommentView show(@PathVariable long id) {
        return Json.CommentView.of(comments.get(id));
    }

    @PostMapping
    ResponseEntity<Json.CommentView> add(@RequestBody Json.NewComment body) {
        if (body.bookId() == null) {
            throw new ValidationException("bookId is required");
        }
        Comment c = comments.add(body.bookId(), body.author(), body.text());
        log.info("Comment created: id={}, bookId={}, author={}, length={}",
                c.id(), c.bookId(), c.author(), c.text().length());
        return ResponseEntity.created(URI.create("/comments/" + c.id())).body(Json.CommentView.of(c));
    }

    @PatchMapping("/{id}")
    Json.CommentView updateText(@PathVariable long id, @RequestBody Json.CommentText body) {
        Comment c = comments.updateText(id, body.text());
        log.info("Comment changed: id={}, bookId={}, length={}", c.id(), c.bookId(), c.text().length());
        return Json.CommentView.of(c);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        Comment c = comments.delete(id);
        log.info("Comment deleted: id={}, bookId={}, author={}, createdAt={}",
                c.id(), c.bookId(), c.author(), c.createdAt());
    }
}
