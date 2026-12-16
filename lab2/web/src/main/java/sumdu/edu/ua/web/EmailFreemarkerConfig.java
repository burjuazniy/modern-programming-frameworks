package sumdu.edu.ua.web;

import freemarker.core.HTMLOutputFormat;
import freemarker.template.TemplateExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EmailFreemarkerConfig {

    @Bean
    public freemarker.template.Configuration freemarkerEmailConfig() {
        var cfg = new freemarker.template.Configuration(freemarker.template.Configuration.VERSION_2_3_32);
        cfg.setClassLoaderForTemplateLoading(getClass().getClassLoader(), "/mail-templates/");
        cfg.setDefaultEncoding("UTF-8");
        // Only .ftlh files are escaped by default; in .ftl a book title could inject HTML into the letter.
        cfg.setOutputFormat(HTMLOutputFormat.INSTANCE);
        // The default handler also prints the error into the output, that is, into the letter.
        cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        return cfg;
    }
}
