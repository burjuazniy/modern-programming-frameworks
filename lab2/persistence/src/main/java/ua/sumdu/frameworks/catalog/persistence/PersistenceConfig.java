package ua.sumdu.frameworks.catalog.persistence;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import ua.sumdu.frameworks.catalog.persistence.entity.BookEntity;
import ua.sumdu.frameworks.catalog.persistence.repository.BookRepository;

/**
 * Boot looks for entities and Spring Data repositories only in the package of the application class (web),
 * and web must not name persistence classes, so the packages are given here.
 */
@Configuration
@EnableJpaRepositories(basePackageClasses = BookRepository.class)
@EntityScan(basePackageClasses = BookEntity.class)
class PersistenceConfig {
}
