package sumdu.edu.ua.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.webmvc.autoconfigure.DispatcherServletRegistrationBean;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Logs where DispatcherServlet is mapped and which controller method serves each route. */
@Component
public class RouteReport implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RouteReport.class);

    private final DispatcherServletRegistrationBean dispatcher;
    private final RequestMappingHandlerMapping routes;

    public RouteReport(DispatcherServletRegistrationBean dispatcher, RequestMappingHandlerMapping routes) {
        this.dispatcher = dispatcher;
        this.routes = routes;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Servlet {} is mapped to {}", dispatcher.getServletName(), dispatcher.getUrlMappings());
        routes.getHandlerMethods().forEach((route, method) -> log.info("Route {} handled by {}#{}",
                route, method.getBeanType().getSimpleName(), method.getMethod().getName()));
    }
}
