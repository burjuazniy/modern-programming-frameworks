package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ua.sumdu.frameworks.catalog.core.error.BookNotFoundException;
import ua.sumdu.frameworks.catalog.core.error.CommentTooOldException;
import ua.sumdu.frameworks.catalog.core.error.InvalidCommentDeleteException;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The service is a mock, so only the way from its exceptions to the HTTP response is tested. */
@SpringBootTest(classes = CatalogApplication.class,
        properties = "spring.datasource.url=jdbc:h2:mem:comment-delete-it;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class CommentDeleteExceptionIT {

    private static final String TOO_OLD = "Коментар створено більше ніж 24 години тому і не може бути видалений";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentService comments;

    private static MockHttpServletRequestBuilder delete() {
        return post("/comments/delete").param("bookId", "1").param("commentId", "2")
                .param("createdAt", "2024-01-01T00:00:00Z");
    }

    private void serviceThrows(RuntimeException e) {
        doThrow(e).when(comments).delete(eq(1L), eq(2L), any());
    }

    @Test
    void tooOldCommentIsBadRequest() throws Exception {
        serviceThrows(new CommentTooOldException(2));
        mockMvc.perform(delete().with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$.error").value(TOO_OLD));
    }

    @Test
    void invalidParametersAreBadRequest() throws Exception {
        serviceThrows(new InvalidCommentDeleteException("commentId", "must be a positive integer"));
        mockMvc.perform(delete().with(csrf()).header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("The parameter commentId is missing or invalid"));
    }

    @Test
    void missingBookIsNotFound() throws Exception {
        serviceThrows(new BookNotFoundException(1));
        mockMvc.perform(delete().with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Книгу не знайдено"));
    }

    @Test
    void browserIsRedirectedInsteadOfJson() throws Exception {
        serviceThrows(new CommentTooOldException(2));
        mockMvc.perform(delete().with(csrf())
                        .header(HttpHeaders.ACCEPT, "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/comments/error"));
    }

    @Test
    void parametersReachTheService() throws Exception {
        mockMvc.perform(delete().with(csrf())).andExpect(redirectedUrl("/books/1"));
        verify(comments).delete(1, 2, Instant.parse("2024-01-01T00:00:00Z"));
    }

    @Test
    void withoutCsrfTokenTheServiceIsNotCalled() throws Exception {
        mockMvc.perform(delete()).andExpect(status().isForbidden());
        verifyNoInteractions(comments);
    }
}
