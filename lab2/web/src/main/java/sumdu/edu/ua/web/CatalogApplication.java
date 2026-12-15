package sumdu.edu.ua.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// The repositories live outside this package, so their package is listed for scanning by name.
@SpringBootApplication(scanBasePackages = {"sumdu.edu.ua.web", "ua.sumdu.frameworks.catalog.persistence"})
@ConfigurationPropertiesScan
public class CatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogApplication.class, args);
    }
}
