package sumdu.edu.ua.web;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;

import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sumdu.edu.ua.web.PageClient.location;

/** Registers through the form and follows the link from the letter that reaches a local SMTP server. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:registration-test;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.username=app",
        "spring.mail.password=test",
        // The local server has a self-signed certificate for another name; TLS itself stays required as in production.
        "spring.mail.properties[mail.smtp.ssl.trust]=localhost",
        "spring.mail.properties[mail.smtp.ssl.checkserveridentity]=false",
        "catalog.base-url=https://books.example.com",
        "catalog.mail.from=catalog@example.com"
})
class RegistrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JavaMailSenderImpl sender;

    @Autowired
    private UserRepositoryPort users;

    private GreenMail smtp;
    private PageClient browser;

    @BeforeEach
    void startSmtp() {
        smtp = new GreenMail(new ServerSetup(0, "localhost", ServerSetup.PROTOCOL_SMTP));
        smtp.setUser("app", "test");
        smtp.start();
        sender.setPort(smtp.getSmtp().getPort());
        browser = new PageClient(port, "uk");
    }

    @AfterEach
    void stopSmtp() {
        smtp.stop();
    }

    private HttpResponse<String> register(String username, String email, String password) throws Exception {
        return browser.post("/register", "username", username, "email", email, "password", password,
                "role", "ADMIN", "enabled", "true");
    }

    @Test
    void registeredUserSignsInOnlyAfterFollowingTheLink() throws Exception {
        assertTrue(location(register("taras", "taras@example.com", "correct horse")).endsWith("/login?registered"));
        Account account = users.findAccount("taras").orElseThrow();
        assertEquals(Role.USER, account.user().role());
        assertTrue(account.passwordHash().startsWith("$2a$10$"));
        assertTrue(location(browser.login("taras", "correct horse")).endsWith("/login?error"));

        MimeMessage letter = smtp.getReceivedMessages()[0];
        assertEquals("taras@example.com", letter.getAllRecipients()[0].toString());
        Matcher link = Pattern.compile("href=\"https://books\\.example\\.com(/confirm\\?code=[\\w-]{43})\"")
                .matcher(letter.getContent().toString());
        assertTrue(link.find(), letter.getContent().toString());

        assertTrue(location(browser.get("/confirm?code=wrong")).endsWith("/login?badcode"));
        assertTrue(location(browser.get(link.group(1))).endsWith("/login?confirmed"));
        assertTrue(location(browser.get(link.group(1))).endsWith("/login?badcode"));
        assertTrue(location(browser.login("taras", "correct horse")).endsWith("/books"));
        assertEquals(200, browser.get("/books").statusCode());
    }

    @Test
    void invalidFormIsShownAgainWithoutThePassword() throws Exception {
        HttpResponse<String> r = register("", "not-an-address", "short-1");
        assertEquals(200, r.statusCode());
        assertContains(r, "Заповніть поле &quot;Логін&quot;", "&quot;Електронна пошта&quot;: введіть правильну адресу",
                "&quot;Пароль&quot;: щонайменше 8 символів");
        assertFalse(r.body().contains("short-1"));
        assertContains(register("long", "long@example.com", "ї".repeat(37)), "Пароль задовгий");
        assertContains(register("Олена", "olena@example.com", "password1"), "Такий логін уже зайнято");
        assertEquals(0, smtp.getReceivedMessages().length);
    }

    @Test
    void accountIsNotCreatedWhenTheLetterCannotBeSent() throws Exception {
        smtp.stop();
        assertContains(register("ivan", "ivan@example.com", "password1"), "обліковий запис не створено");
        assertTrue(users.findByUsername("ivan").isEmpty());
    }

    private static void assertContains(HttpResponse<String> r, String... parts) {
        for (String part : parts) {
            assertTrue(r.body().contains(part), () -> "No [" + part + "] in:\n" + r.body());
        }
    }
}
