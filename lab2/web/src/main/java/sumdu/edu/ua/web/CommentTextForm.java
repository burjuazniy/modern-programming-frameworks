package sumdu.edu.ua.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

public class CommentTextForm {

    @NotBlank
    @Size(max = CommentService.MAX_TEXT)
    private String text;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
