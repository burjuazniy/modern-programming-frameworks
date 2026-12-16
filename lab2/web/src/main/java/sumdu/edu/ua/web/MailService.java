package sumdu.edu.ua.web;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import ua.sumdu.frameworks.catalog.core.model.Book;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private static final DateTimeFormatter ADDED = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final JavaMailSender mailSender;
    private final EmailTemplateProcessor templates;
    private final CatalogMailProperties properties;
    private final Clock clock;

    public MailService(JavaMailSender mailSender, EmailTemplateProcessor templates, CatalogMailProperties properties,
                       Clock clock) {
        this.mailSender = mailSender;
        this.templates = templates;
        this.properties = properties;
        this.clock = clock;
    }

    /** Never throws: the book is already saved, so a letter that failed for any reason is only logged. */
    public void sendNewBookEmail(Book book) {
        if (properties.to().isBlank()) {
            log.info("Email about book {} is skipped: no recipient is configured", book.id());
            return;
        }
        try {
            mailSender.send(newBookMessage(book));
            log.info("Email about book {} sent to {}", book.id(), properties.to());
        } catch (MessagingException | RuntimeException e) {
            log.error("Email about book {} was not sent", book.id(), e);
        }
    }

    private MimeMessage newBookMessage(Book book) throws MessagingException {
        LocalDateTime added = LocalDateTime.ofInstant(clock.instant(), ZoneId.systemDefault());
        String html = templates.process("new_book.ftl", Map.of(
                "title", book.title(),
                "author", book.author(),
                "year", book.year(),
                "added", ADDED.format(added),
                "logoUrl", properties.logoUrl(),
                "currentYear", added.getYear()));

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
        helper.setFrom(properties.from());
        helper.setTo(properties.to());
        helper.setSubject("Нова книга в каталозі: " + book.title());
        helper.setText(html, true);
        return message;
    }
}
