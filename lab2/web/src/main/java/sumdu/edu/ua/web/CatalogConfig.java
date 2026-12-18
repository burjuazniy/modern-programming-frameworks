package sumdu.edu.ua.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.ConfirmationPort;
import ua.sumdu.frameworks.catalog.core.port.PasswordHashPort;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;
import ua.sumdu.frameworks.catalog.core.service.AccountService;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;
import ua.sumdu.frameworks.catalog.core.service.UserService;

import java.time.Clock;

/**
 * Core stays free of Spring annotations, so its services become beans here. Spring still applies the standard
 * jakarta annotations on them: Transactional and RolesAllowed.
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
    public AccountService accountService(UserRepositoryPort users, PasswordHashPort passwords,
                                         ConfirmationPort confirmations, Clock clock) {
        return new AccountService(users, passwords, confirmations, clock);
    }

    @Bean
    public CommentService commentService(CommentRepositoryPort comments, CatalogService catalog, UserService users,
                                         Clock clock) {
        return new CommentService(comments, catalog, users, clock);
    }
}
