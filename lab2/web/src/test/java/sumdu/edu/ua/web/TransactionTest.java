package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.service.CommentService;
import ua.sumdu.frameworks.catalog.core.service.UserService;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Core services carry jakarta.transaction.Transactional; this checks that Spring really applies it. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:transaction-test;DB_CLOSE_DELAY=-1",
        "catalog.mail.to="
})
class TransactionTest {

    @MockitoBean
    private CommentRepositoryPort comments;

    @Autowired
    private CommentService commentService;

    @Autowired
    private UserService users;

    @Test
    void newUserIsRolledBackWhenTheCommentCannotBeSaved() {
        when(comments.add(anyLong(), anyLong(), anyString(), any())).thenThrow(new DataAccessResourceFailureException("down"));

        assertThrows(DataAccessResourceFailureException.class, () -> commentService.add(1, "Новачок", "text"));

        assertFalse(users.findAll().stream().anyMatch(u -> u.username().equals("Новачок")));
    }
}
