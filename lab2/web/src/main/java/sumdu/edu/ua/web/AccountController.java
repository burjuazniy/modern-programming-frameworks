package sumdu.edu.ua.web;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ua.sumdu.frameworks.catalog.core.error.ConfirmationNotSentException;
import ua.sumdu.frameworks.catalog.core.error.UsernameTakenException;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.service.AccountService;

import java.util.Optional;

/** POST /login and POST /logout have no methods here: Spring Security's filters answer them. */
@Controller
public class AccountController {

    private static final Logger log = LoggerFactory.getLogger(AccountController.class);

    private final AccountService accounts;

    public AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/login")
    String login() {
        return "auth/login";
    }

    @GetMapping("/register")
    String registerForm(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        return "auth/register";
    }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute RegistrationForm registrationForm, BindingResult errors) {
        String password = registrationForm.getPassword();
        if (password != null && !AccountService.fitsBcrypt(password)) {
            errors.rejectValue("password", "password.tooLong");
        }
        if (errors.hasErrors()) {
            return "auth/register";
        }
        try {
            User user = accounts.register(registrationForm.getUsername(), registrationForm.getEmail(), password);
            log.info("Account registered, waiting for confirmation: id={}", user.id());
        } catch (UsernameTakenException e) {
            errors.rejectValue("username", "username.taken");
            return "auth/register";
        } catch (ConfirmationNotSentException e) {
            log.error("Account was not created: the confirmation letter was not sent", e);
            errors.rejectValue("email", "email.notSent");
            return "auth/register";
        }
        return "redirect:/login?registered";
    }

    @GetMapping("/confirm")
    String confirm(@RequestParam String code) {
        Optional<User> user = accounts.confirm(code);
        user.ifPresent(u -> log.info("Account confirmed: id={}", u.id()));
        return user.isPresent() ? "redirect:/login?confirmed" : "redirect:/login?badcode";
    }
}
