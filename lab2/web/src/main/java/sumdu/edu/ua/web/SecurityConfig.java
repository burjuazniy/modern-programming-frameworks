package sumdu.edu.ua.web;

import jakarta.servlet.DispatcherType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import ua.sumdu.frameworks.catalog.core.port.PasswordHashPort;

/** In every chain the first matching rule decides. jsr250Enabled turns on @RolesAllowed, which core uses. */
@Configuration
@EnableMethodSecurity(jsr250Enabled = true)
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public PasswordHashPort passwordHashPort(PasswordEncoder encoder) {
        return encoder::encode;
    }

    /**
     * Programs send the password with each request (HTTP Basic). There is no session cookie that another site could
     * make a browser send, so the chain needs no CSRF token.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiChain(HttpSecurity http, ApiErrors errors) throws Exception {
        return http.securityMatcher("/api/**")
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"))
                .httpBasic(basic -> basic.authenticationEntryPoint(errors::unauthorized))
                .exceptionHandling(e -> e.accessDeniedHandler(errors::forbidden))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .build();
    }

    /** The console is built of frames and its forms know nothing about CSRF tokens. */
    @Bean
    @Order(2)
    public SecurityFilterChain h2ConsoleChain(HttpSecurity http) throws Exception {
        return http.securityMatcher(PathRequest.toH2Console())
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login"))
                        .accessDeniedHandler(accessDeniedPage()))
                .csrf(csrf -> csrf.disable())
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .build();
    }

    @Bean
    @Order(3)
    public SecurityFilterChain pagesChain(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                        // The original request has been checked already; these dispatches only render its error page.
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers("/login", "/register", "/confirm", "/403", "/404").permitAll()
                        .requestMatchers("/books/add", "/books/*/edit").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/books/**", "/users/*/comments").hasAnyRole("USER", "ADMIN")
                        .requestMatchers("/books/**", "/comments/**", "/users/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/books", true))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .exceptionHandling(e -> e.accessDeniedHandler(accessDeniedPage()))
                .build();
    }

    private static AccessDeniedHandler accessDeniedPage() {
        AccessDeniedHandlerImpl page = new AccessDeniedHandlerImpl();
        page.setErrorPage("/403");
        return (req, resp, e) -> {
            log.warn("Access denied: user={}, {} {}: {}",
                    req.getRemoteUser(), req.getMethod(), RequestLogFilter.target(req), e.getMessage());
            page.handle(req, resp, e);
        };
    }
}
