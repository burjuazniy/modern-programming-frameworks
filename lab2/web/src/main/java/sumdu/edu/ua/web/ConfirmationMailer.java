package sumdu.edu.ua.web;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import ua.sumdu.frameworks.catalog.core.error.ConfirmationNotSentException;
import ua.sumdu.frameworks.catalog.core.port.ConfirmationPort;
import ua.sumdu.frameworks.catalog.core.service.AccountService;

import java.util.Map;

@Component
public class ConfirmationMailer implements ConfirmationPort {

    private final JavaMailSender mailSender;
    private final EmailTemplateProcessor templates;
    private final CatalogMailProperties mail;
    private final CatalogProperties catalog;

    public ConfirmationMailer(JavaMailSender mailSender, EmailTemplateProcessor templates, CatalogMailProperties mail,
                              CatalogProperties catalog) {
        this.mailSender = mailSender;
        this.templates = templates;
        this.mail = mail;
        this.catalog = catalog;
    }

    @Override
    public void send(String username, String email, String code) {
        try {
            // The address comes from the settings: one built from the request's Host header could be forged
            // to send the code to another site.
            String html = templates.process("confirm.ftl", Map.of(
                    "username", username,
                    "link", catalog.baseUrl() + "/confirm?code=" + code,
                    "hours", AccountService.CODE_LIFETIME.toHours()));
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(mail.from());
            helper.setTo(email);
            helper.setSubject("Підтвердження реєстрації в каталозі книг");
            helper.setText(html, true);
            mailSender.send(message);
        } catch (MessagingException | RuntimeException e) {
            throw new ConfirmationNotSentException("Confirmation letter was not sent", e);
        }
    }
}
