package sumdu.edu.ua.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import ua.sumdu.frameworks.catalog.core.service.CommentService;
import ua.sumdu.frameworks.catalog.core.service.UserService;

@Controller
@RequestMapping("/users")
public class UsersController {

    private final UserService userService;
    private final CommentService commentService;

    public UsersController(UserService userService, CommentService commentService) {
        this.userService = userService;
        this.commentService = commentService;
    }

    @GetMapping
    String list(Model model) {
        model.addAttribute("users", userService.findAll());
        return "users";
    }

    @GetMapping("/{id}/comments")
    String userComments(@PathVariable long id, Model model) {
        model.addAttribute("comments", commentService.getCommentsByUser(id));
        model.addAttribute("username", userService.findById(id).username());
        return "user-comments";
    }
}
