package ua.sumdu.frameworks.catalog;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.CommentRepositoryPort;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * Lives in the web module because only its test classpath holds all three modules
 * (persistence is a runtime dependency of web).
 */
@AnalyzeClasses(packages = {"ua.sumdu.frameworks.catalog", "sumdu.edu.ua.web"},
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String CORE = "ua.sumdu.frameworks.catalog.core..";
    private static final String PERSISTENCE = "ua.sumdu.frameworks.catalog.persistence..";
    private static final String WEB = "sumdu.edu.ua.web..";

    @ArchTest
    static final ArchRule web_does_not_depend_on_persistence = noClasses()
            .that().resideInAPackage(WEB)
            .should().dependOnClassesThat().resideInAPackage(PERSISTENCE);

    @ArchTest
    static final ArchRule core_does_not_depend_on_spring_servlet_jpa_or_h2 = noClasses()
            .that().resideInAPackage(CORE)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta.servlet..", "jakarta.persistence..", "org.hibernate..",
                    "org.h2..");

    @ArchTest
    static final ArchRule no_module_uses_jdbc_directly = noClasses()
            .should().dependOnClassesThat().resideInAnyPackage(
                    "java.sql..", "javax.sql..", "org.springframework.jdbc..");

    @ArchTest
    static final ArchRule entities_live_only_in_persistence = classes()
            .that().areAnnotatedWith(jakarta.persistence.Entity.class)
            .should().resideInAPackage(PERSISTENCE);

    @ArchTest
    static final ArchRule controllers_live_only_in_web = classes()
            .that().haveSimpleNameEndingWith("Controller")
            .should().resideInAPackage(WEB);

    @ArchTest
    static final ArchRule spring_mvc_is_used_only_in_web = noClasses()
            .that().resideOutsideOfPackage(WEB)
            .should().dependOnClassesThat().resideInAPackage("org.springframework.web..");

    @ArchTest
    static final ArchRule spring_security_is_used_only_in_web = noClasses()
            .that().resideOutsideOfPackage(WEB)
            .should().dependOnClassesThat().resideInAPackage("org.springframework.security..");

    @ArchTest
    static final ArchRule repositories_live_only_in_persistence = classes()
            .that().haveSimpleNameEndingWith("Dao")
            .or().haveSimpleNameEndingWith("Repository")
            .or().implement(CatalogRepositoryPort.class)
            .or().implement(CommentRepositoryPort.class)
            .or().implement(UserRepositoryPort.class)
            .should().resideInAPackage(PERSISTENCE);

    @ArchTest
    static final ArchRule layers = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Core").definedBy(CORE)
            .layer("Persistence").definedBy(PERSISTENCE)
            .layer("Web").definedBy(WEB)
            .whereLayer("Web").mayNotBeAccessedByAnyLayer()
            .whereLayer("Persistence").mayNotBeAccessedByAnyLayer()
            .whereLayer("Core").mayOnlyBeAccessedByLayers("Persistence", "Web");

    @ArchTest
    static final ArchRule core_classes_have_public_constructors = constructors()
            .that().areDeclaredInClassesThat().resideInAPackage(CORE)
            // Java makes every enum constructor private.
            .and().areDeclaredInClassesThat().areNotEnums()
            .should().bePublic();
}
