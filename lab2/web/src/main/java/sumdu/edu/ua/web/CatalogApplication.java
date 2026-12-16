package sumdu.edu.ua.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.freemarker.autoconfigure.FreeMarkerAutoConfiguration;

// The repositories live outside this package, so their package is listed for scanning by name.
// FreeMarker renders only letters (EmailFreemarkerConfig); its auto-configuration would add a second view resolver
// next to Thymeleaf, and spring.freemarker.enabled=false does not remove that resolver.
@SpringBootApplication(
        scanBasePackages = {"sumdu.edu.ua.web", "ua.sumdu.frameworks.catalog.persistence"},
        exclude = FreeMarkerAutoConfiguration.class)
@ConfigurationPropertiesScan
public class CatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogApplication.class, args);
    }
}
