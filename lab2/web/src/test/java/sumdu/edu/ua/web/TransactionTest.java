package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ua.sumdu.frameworks.catalog.core.error.ConfirmationNotSentException;
import ua.sumdu.frameworks.catalog.core.port.ConfirmationPort;
import ua.sumdu.frameworks.catalog.core.service.AccountService;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

/** Core services carry jakarta.transaction.Transactional; this checks that Spring really applies it. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:transaction-test;DB_CLOSE_DELAY=-1")
class TransactionTest {

    @MockitoBean
    private ConfirmationPort confirmations;

    @Autowired
    private AccountService accounts;

    @Test
    void newUserIsRolledBackWhenTheLetterCannotBeSent() {
        doThrow(new ConfirmationNotSentException("down", null))
                .when(confirmations).send(anyString(), anyString(), anyString());

        assertThrows(ConfirmationNotSentException.class,
                () -> accounts.register("newcomer", "newcomer@example.com", "password1"));

        assertTrue(accounts.findAccount("newcomer").isEmpty());
    }
}
