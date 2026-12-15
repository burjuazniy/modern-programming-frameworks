package sumdu.edu.ua.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class AppInfoService {

    private final String name;
    private final CatalogProperties properties;
    private final CatalogService catalog;
    private final Clock clock;
    private final Instant startedAt;

    public AppInfoService(@Value("${spring.application.name}") String name, CatalogProperties properties,
                          CatalogService catalog, Clock clock) {
        this.name = name;
        this.properties = properties;
        this.catalog = catalog;
        this.clock = clock;
        this.startedAt = clock.instant();
    }

    public AppInfo info() {
        long books = catalog.search(null, new PageRequest(1, 1, PageRequest.Sort.parse("id"))).totalItems();
        return new AppInfo(name, properties.title(), properties.defaultPageSize(), books,
                Duration.between(startedAt, clock.instant()).toSeconds());
    }

    public record AppInfo(String name, String title, int defaultPageSize, long books, long uptimeSeconds) {
    }
}
