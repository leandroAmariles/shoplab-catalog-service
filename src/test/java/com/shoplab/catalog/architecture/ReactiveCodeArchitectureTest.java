package com.shoplab.catalog.architecture;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shoplab.catalog.architecture.violations.reactive.DependsOnJdbcAdapter;
import com.shoplab.catalog.architecture.violations.reactive.PicksAThread;
import com.shoplab.catalog.architecture.violations.reactive.WaitsForAFlux;
import com.shoplab.catalog.architecture.violations.reactive.WaitsForAMono;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** The production code composes publishers: it never picks a thread, waits or reaches into the JDBC adapters. */
class ReactiveCodeArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.shoplab.catalog");

    private static final ArchRule SCHEDULERS_ONLY_IN_THE_BRIDGE = noClasses()
            .that(DescribedPredicate.not(resideInAPackage("..blocking..")))
            .should().dependOnClassesThat().haveFullyQualifiedName(Schedulers.class.getName())
            .allowEmptyShould(true);

    private static final ArchRule NOTHING_WAITS_FOR_A_PUBLISHER = noClasses()
            .should().callMethodWhere(new DescribedPredicate<JavaCall<?>>("a block*() of Mono or Flux") {
                @Override
                public boolean test(JavaCall<?> call) {
                    return call.getName().startsWith("block")
                            && (call.getTargetOwner().isAssignableTo(Mono.class)
                            || call.getTargetOwner().isAssignableTo(Flux.class));
                }
            })
            .allowEmptyShould(true);

    private static final ArchRule NOBODY_DEPENDS_ON_THE_JDBC_ADAPTERS = noClasses()
            .that(DescribedPredicate.not(resideInAPackage("..persistence.jdbc..")))
            .should().dependOnClassesThat().resideInAPackage("..persistence.jdbc..")
            .allowEmptyShould(true);

    @Test
    void productionCodeFollowsTheThreeRules() {
        SCHEDULERS_ONLY_IN_THE_BRIDGE.check(PRODUCTION);
        NOTHING_WAITS_FOR_A_PUBLISHER.check(PRODUCTION);
        NOBODY_DEPENDS_ON_THE_JDBC_ADAPTERS.check(PRODUCTION);
    }

    @Test
    void rejectsAThreadPickedOutsideTheBridge() {
        assertFails(SCHEDULERS_ONLY_IN_THE_BRIDGE, PicksAThread.class);
    }

    @ParameterizedTest
    @ValueSource(classes = {WaitsForAMono.class, WaitsForAFlux.class})
    void rejectsWaitingForAPublisher(Class<?> fixture) {
        assertFails(NOTHING_WAITS_FOR_A_PUBLISHER, fixture);
    }

    @Test
    void rejectsADependencyOnTheJdbcAdapters() {
        assertFails(NOBODY_DEPENDS_ON_THE_JDBC_ADAPTERS, DependsOnJdbcAdapter.class);
    }

    @Test
    void acceptsAClassThatOnlyComposes() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                com.shoplab.catalog.architecture.violations.domain.MonoInDomain.class);

        assertThatCode(() -> {
            SCHEDULERS_ONLY_IN_THE_BRIDGE.check(classes);
            NOTHING_WAITS_FOR_A_PUBLISHER.check(classes);
            NOBODY_DEPENDS_ON_THE_JDBC_ADAPTERS.check(classes);
        }).doesNotThrowAnyException();
    }

    private static void assertFails(ArchRule rule, Class<?> fixture) {
        JavaClasses classes = new ClassFileImporter().importClasses(fixture);

        assertThatThrownBy(() -> rule.check(classes)).isInstanceOf(AssertionError.class);
    }
}
