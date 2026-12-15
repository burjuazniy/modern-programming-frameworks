package sumdu.edu.ua.web;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import javax.sql.DataSource;
import java.util.Arrays;
import java.util.List;

/** Logs the application's own beans and what was injected into each of them once the context is ready. */
@Component
public class BeanReport implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BeanReport.class);

    private final ConfigurableApplicationContext context;

    // Field injection is here to demonstrate it; a constructor keeps the field final and works without Spring.
    @Autowired
    private CatalogProperties properties;

    public BeanReport(ConfigurableApplicationContext context) {
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments args) {
        ConfigurableListableBeanFactory factory = context.getBeanFactory();
        for (String name : context.getBeanDefinitionNames()) {
            Class<?> type = context.getType(name);
            if (type != null && isOwn(factory, name, type)) {
                List<String> injected = Arrays.stream(factory.getDependenciesForBean(name))
                        .map(BeanReport::shortName).toList();
                log.info("Bean {} ({}) uses {}", shortName(name), ClassUtils.getUserClass(type).getSimpleName(), injected);
            }
        }
        log.info("Auto-configured DataSource: {}", context.getBean(DataSource.class).getClass().getName());
        log.info("Beans in the context: {}, settings: {}", context.getBeanDefinitionCount(), properties);
    }

    @PreDestroy
    void closing() {
        log.info("Context is closing, beans are being destroyed");
    }

    private static boolean isOwn(ConfigurableListableBeanFactory factory, String name, Class<?> type) {
        String pkg = ClassUtils.getUserClass(type).getPackageName();
        // The Clock bean has a JDK type and is recognised only by the configuration class that creates it.
        return pkg.startsWith("sumdu.edu.ua") || pkg.startsWith("ua.sumdu")
                || "catalogConfig".equals(factory.getBeanDefinition(name).getFactoryBeanName());
    }

    // @ConfigurationProperties beans are named "prefix-fully.qualified.Class".
    private static String shortName(String bean) {
        return bean.substring(bean.lastIndexOf('.') + 1);
    }
}
