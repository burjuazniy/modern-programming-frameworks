package sumdu.edu.ua.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

public class CommentForm extends CommentTextForm {

    @NotBlank
    @Size(max = CommentService.MAX_AUTHOR)
    private String author;

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }
}
