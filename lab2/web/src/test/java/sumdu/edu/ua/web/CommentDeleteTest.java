package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import ua.sumdu.frameworks.catalog.core.error.NotFoundException;
import ua.sumdu.frameworks.catalog.core.model.Comment;
import ua.sumdu.frameworks.catalog.core.service.AccountService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole way with the real service, database and aspects. Comment 1 of book 1 is two days old. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comment-delete;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@ExtendWith(OutputCaptureExtension.class)
class CommentDeleteTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CommentService comments;

    @Autowired
    private AccountService accounts;

    private ResultActions delete(String bookId, String commentId, String createdAt) throws Exception {
        return mockMvc.perform(post("/comments/delete").with(csrf())
                .param("bookId", bookId).param("commentId", commentId).param("createdAt", createdAt));
    }

    @Test
    void deletesFreshCommentAndLogsTheCall(CapturedOutput output) throws Exception {
        Comment c = comments.add(2, comments.get(1).user().username(), "Fresh");
        delete("2", "" + c.id(), c.createdAt().toString()).andExpect(redirectedUrl("/books/2"));

        assertThrows(NotFoundException.class, () -> comments.get(c.id()));
        String call = "CommentService.delete(bookId=2, commentId=" + c.id() + ")";
        assertTrue(output.getOut().contains("Calling " + call), output.getOut());
        assertTrue(output.getOut().contains(call + " finished in "));
        assertTrue(output.getOut().contains("ServiceTimingAspect - CommentService.delete took "));
    }

    @Test
    void forgedFreshTimeDoesNotDeleteOldComment(CapturedOutput output) throws Exception {
        delete("1", "1", Instant.now().toString()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        "Коментар створено більше ніж 24 години тому і не може бути видалений"));
        comments.get(1);
        assertTrue(output.getOut().contains("CommentService.delete(bookId=1, commentId=1) failed in "));
    }

    @ParameterizedTest
    @CsvSource({
            "0,   1,   2999-01-01T00:00:00Z, 400, bookId",
            "1,   -1,  2999-01-01T00:00:00Z, 400, commentId",
            "1,   1,   '',                   400, createdAt",
            "abc, 1,   2999-01-01T00:00:00Z, 400, bookId",
            "1,   1,   yesterday,            400, createdAt",
            "999, 1,   2999-01-01T00:00:00Z, 404, Книгу не знайдено",
            "1,   999, 2999-01-01T00:00:00Z, 404, відгук",
    })
    void errorsAreJson(String bookId, String commentId, String createdAt, int status, String text) throws Exception {
        delete(bookId, commentId, createdAt).andExpect(status().is(status))
                .andExpect(jsonPath("$.error").value(containsString(text)));
    }

    @Test
    void commentOfAnotherBookIsNotFound() throws Exception {
        Comment c = comments.add(3, comments.get(1).user().username(), "Of book 3");
        delete("2", "" + c.id(), c.createdAt().toString()).andExpect(status().isNotFound());
        comments.get(c.id());
    }

    @Test
    void missingParametersAreJsonToo() throws Exception {
        mockMvc.perform(post("/comments/delete").with(csrf())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Некоректне або відсутнє значення параметра bookId"));
    }

    @Test
    void timingAspectDoesNotLogPasswords(CapturedOutput output) {
        assertThrows(RuntimeException.class, () -> accounts.register("", "a@example.com", "secret-password"));
        assertTrue(output.getOut().contains("AccountService.register took "));
        assertFalse(output.getAll().contains("secret-password"));
    }
}
