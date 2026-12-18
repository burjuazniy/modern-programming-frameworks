package sumdu.edu.ua.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;

/** Writes who signed in, failed to or signed out; the password is never logged. */
@Component
public class SecurityAuditListener {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditListener.class);

    @EventListener
    void signedIn(AuthenticationSuccessEvent event) {
        Authentication auth = event.getAuthentication();
        // Security 7 also adds a FACTOR_ authority that tells how the user signed in.
        List<String> roles = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_")).toList();
        log.info("Login succeeded: user={}, roles={}", name(auth), roles);
    }

    @EventListener
    void signInFailed(AbstractAuthenticationFailureEvent event) {
        log.warn("Login failed: user={}, reason={}",
                name(event.getAuthentication()), event.getException().getClass().getSimpleName());
    }

    @EventListener
    void signedOut(LogoutSuccessEvent event) {
        log.info("Logout: user={}", name(event.getAuthentication()));
    }

    // A failed login carries whatever was typed; line breaks in it could forge log lines.
    private static String name(Authentication auth) {
        return auth.getName().replaceAll("\\p{Cntrl}", "?");
    }
}
