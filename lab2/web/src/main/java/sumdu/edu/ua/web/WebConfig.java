package sumdu.edu.ua.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.accept.HeaderContentNegotiationStrategy;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Takes full control of Spring MVC. {@code @EnableWebMvc} switches off Spring Boot's own MVC setup together with
 * its static files and welcome page, so both are declared here. DispatcherServlet and the Thymeleaf view resolver
 * are still registered by Boot.
 */
@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {

    private static final HeaderContentNegotiationStrategy ACCEPT = new HeaderContentNegotiationStrategy();

    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer.strategies(List.of(WebConfig::acceptedTypes));
    }

    /**
     * A browser asks for text/html but ends its Accept header with a wildcard, and Spring would let that wildcard
     * pick the JSON error handler. Comment pages exist only as HTML, so there the wildcard can be dropped.
     */
    private static List<MediaType> acceptedTypes(NativeWebRequest request) throws HttpMediaTypeNotAcceptableException {
        List<MediaType> types = ACCEPT.resolveMediaTypes(request);
        HttpServletRequest http = request.getNativeRequest(HttpServletRequest.class);
        boolean commentPage = http != null && http.getRequestURI().startsWith("/comments");
        return commentPage && types.stream().anyMatch(MediaType.TEXT_HTML::equalsTypeAndSubtype)
                ? List.of(MediaType.TEXT_HTML) : types;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/css/**").addResourceLocations("classpath:/static/css/");
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", "/books");
    }
}
