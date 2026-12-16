package sumdu.edu.ua.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Who gets the letters about new books; the SMTP server itself is set in spring.mail. */
@ConfigurationProperties("catalog.mail")
public record CatalogMailProperties(String from, String to, String logoUrl) {
}
