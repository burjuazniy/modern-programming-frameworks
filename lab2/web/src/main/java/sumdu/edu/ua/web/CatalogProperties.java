package sumdu.edu.ua.web;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The application's own settings: the "catalog" section of application.yaml. */
@ConfigurationProperties("catalog")
public record CatalogProperties(String title, int defaultPageSize, String baseUrl) {
}
