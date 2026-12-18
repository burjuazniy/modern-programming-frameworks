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
import org.springframework.context.ApplicationContext;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.web.servlet.view.freemarker.FreeMarkerViewResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static sumdu.edu.ua.web.PageClient.location;

/** Adds books through the form and reads the letters that reach a local SMTP server. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:mail-test;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.username=app",
        "spring.mail.password=test",
        // The local server has a self-signed certificate for another name; TLS itself stays required as in production.
        "spring.mail.properties[mail.smtp.ssl.trust]=localhost",
        "spring.mail.properties[mail.smtp.ssl.checkserveridentity]=false",
        "catalog.admin.username=" + PageClient.ADMIN,
        "catalog.admin.password=" + PageClient.ADMIN_PASSWORD,
        "catalog.mail.from=catalog@example.com",
        "catalog.mail.to=reader@example.com"
})
class NewBookMailTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JavaMailSenderImpl sender;

    @Autowired
    private ApplicationContext context;

    private GreenMail smtp;

    @BeforeEach
    void startSmtp() {
        smtp = new GreenMail(new ServerSetup(0, "localhost", ServerSetup.PROTOCOL_SMTP));
        smtp.setUser("app", "test");
        smtp.start();
        sender.setPort(smtp.getSmtp().getPort());
        sender.setPassword("test");
    }

    @AfterEach
    void stopSmtp() {
        smtp.stop();
    }

    private String addBook(String title, String author, int year) throws Exception {
        return location(PageClient.admin(port, "uk")
                .post("/books/add", "title", title, "author", author, "year", String.valueOf(year)));
    }

    private MimeMessage onlyLetter() {
        assertEquals(1, smtp.getReceivedMessages().length);
        return smtp.getReceivedMessages()[0];
    }

    @Test
    void newBookIsAnnouncedByHtmlLetter() throws Exception {
        addBook("Кобзар", "Тарас Шевченко", 1840);

        MimeMessage letter = onlyLetter();
        assertEquals("Нова книга в каталозі: Кобзар", letter.getSubject());
        assertEquals("catalog@example.com", letter.getFrom()[0].toString());
        assertEquals("reader@example.com", letter.getAllRecipients()[0].toString());
        assertEquals("text/html;charset=utf-8", letter.getContentType().toLowerCase().replace(" ", ""));

        String html = letter.getContent().toString();
        assertTrue(html.contains("<b>Кобзар</b>"), html);
        assertTrue(html.contains("Автор: Тарас Шевченко"), html);
        assertTrue(html.contains("Рік видання: 1840<"), html);
        assertTrue(html.contains("Раритетне видання!"), html);
        assertTrue(html.matches("(?s).*Додано: \\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}<.*"), html);
        assertTrue(html.contains("/static/img/logo.png\""), html);
    }

    @Test
    void bookFrom2000IsNotRare() throws Exception {
        addBook("Modern book", "Author", 2000);
        assertFalse(onlyLetter().getContent().toString().contains("Раритетне видання"));
    }

    @Test
    void bookFieldsAreEscapedInLetter() throws Exception {
        addBook("<img src=x>", "A & B", 2020);
        String html = onlyLetter().getContent().toString();
        assertTrue(html.contains("&lt;img src=x&gt;"), html);
        assertTrue(html.contains("A &amp; B"), html);
    }

    @Test
    void bookIsSavedWhenSmtpRejectsPasswordOrIsDown() throws Exception {
        sender.setPassword("wrong");
        assertSaved(addBook("Wrong password", "Author", 2020));
        assertEquals(0, smtp.getReceivedMessages().length);

        smtp.stop();
        assertSaved(addBook("Server is down", "Author", 2020));
    }

    private void assertSaved(String page) throws Exception {
        assertEquals(200, PageClient.admin(port, "uk").get(page).statusCode());
    }

    @Test
    void pagesAreStillRenderedByThymeleafOnly() {
        assertEquals(0, context.getBeanNamesForType(FreeMarkerViewResolver.class).length);
    }
}
