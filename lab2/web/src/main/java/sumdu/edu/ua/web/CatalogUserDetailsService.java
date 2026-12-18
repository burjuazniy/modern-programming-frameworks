package sumdu.edu.ua.web;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.service.AccountService;

/** Gives Spring Security the accounts from the database; core itself must not depend on Spring. */
@Service
public class CatalogUserDetailsService implements UserDetailsService {

    private final AccountService accounts;

    public CatalogUserDetailsService(AccountService accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        Account account = accounts.findAccount(username)
                .orElseThrow(() -> new UsernameNotFoundException("No account for this username"));
        return User.withUsername(account.user().username())
                .password(account.passwordHash())
                .roles(account.user().role().name())
                .disabled(!account.enabled())
                .build();
    }
}
