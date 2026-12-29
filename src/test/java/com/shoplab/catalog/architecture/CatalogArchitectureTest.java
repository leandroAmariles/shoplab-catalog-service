package com.shoplab.catalog.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shoplab.catalog.architecture.violations.domain.MonoInDomain;
import com.shoplab.catalog.architecture.violations.domain.SchedulersInDomain;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

class CatalogArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.shoplab.catalog");

    /** The ports of the domain answer with {@code Mono} and {@code Flux}; nothing else of Reactor gets in. */
    private static final ArchRule DOMAIN_IS_PLAIN_JAVA = noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat(resideInAnyPackage(
                    "..application..", "..infrastructure..", "..api..", "..mcp..", "org.springframework..")
                    .or(resideInAPackage("reactor..").and(not(resideInAPackage("reactor.core.publisher")))));

    @Test
    void domainIsPlainJava() {
        DOMAIN_IS_PLAIN_JAVA.check(CLASSES);
    }

    @Test
    void domainRuleRejectsSchedulers() {
        JavaClasses fixture = new ClassFileImporter().importClasses(SchedulersInDomain.class);

        assertThatThrownBy(() -> DOMAIN_IS_PLAIN_JAVA.check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("reactor.core.scheduler.Schedulers");
    }

    @Test
    void domainRuleAcceptsMonoAlone() {
        JavaClasses fixture = new ClassFileImporter().importClasses(MonoInDomain.class);

        assertThatCode(() -> DOMAIN_IS_PLAIN_JAVA.check(fixture)).doesNotThrowAnyException();
    }

    @Test
    void entryPointsReachTheDatabaseOnlyThroughUseCases() {
        noClasses().that().resideInAnyPackage("..api..", "..mcp..", "..application..")
                .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
                .check(CLASSES);
    }

    @Test
    void noCodeComesFromTheMonolithOrAnotherService() {
        noClasses().should().dependOnClassesThat().resideInAnyPackage(
                        "com.shoplab.helpdesk..", "com.shoplab.chat..", "com.shoplab.retrieval..",
                        "com.shoplab.eval..", "com.shoplab.orders..")
                .check(CLASSES);
    }
}
