package sumdu.edu.ua.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Locale;

/**
 * A request without Accept-Language would get the language of the server's OS. The resolver is created by
 * {@code @EnableWebMvc}, and a bean of ours with its name would be refused, so the existing one is configured.
 */
@Configuration
public class LocaleConfig {

    @Autowired
    void answerInUkrainianByDefault(LocaleResolver resolver) {
        ((AcceptHeaderLocaleResolver) resolver).setDefaultLocale(Locale.of("uk"));
    }
}
