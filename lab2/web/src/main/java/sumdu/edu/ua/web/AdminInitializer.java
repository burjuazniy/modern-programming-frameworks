package sumdu.edu.ua.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ua.sumdu.frameworks.catalog.core.service.AccountService;

/** Registration gives only the USER role, so the first administrator comes from the server's environment. */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AccountService accounts;
    private final String username;
    private final String password;

    public AdminInitializer(AccountService accounts, @Value("${catalog.admin.username}") String username,
                            @Value("${catalog.admin.password}") String password) {
        this.accounts = accounts;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (accounts.hasAdmin()) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            log.warn("There is no administrator: set ADMIN_USERNAME and ADMIN_PASSWORD and restart");
            return;
        }
        log.info("Administrator created: {}", accounts.addFirstAdmin(username, password));
    }
}
