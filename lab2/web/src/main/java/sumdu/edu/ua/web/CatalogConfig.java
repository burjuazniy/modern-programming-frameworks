package sumdu.edu.ua.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

import java.time.Clock;

/** Core stays free of Spring annotations, so its services become beans here. */
@Configuration
public class CatalogConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public CatalogService catalogService(CatalogRepositoryPort books) {
        return new CatalogService(books);
    }

    @Bean
    public CommentService commentService(CommentRepositoryPort comments, CatalogService catalog, Clock clock) {
        return new CommentService(comments, catalog, clock);
    }
}
