package sumdu.edu.ua.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;
import ua.sumdu.frameworks.catalog.core.service.UserService;

import java.time.Clock;

/**
 * Core stays free of Spring annotations, so its services become beans here. Spring still wraps them in transactions:
 * it reads the standard jakarta.transaction.Transactional on the service classes.
 */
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
    public UserService userService(UserRepositoryPort users) {
        return new UserService(users);
    }

    @Bean
    public CommentService commentService(CommentRepositoryPort comments, CatalogService catalog, UserService users,
                                         Clock clock) {
        return new CommentService(comments, catalog, users, clock);
    }
}
