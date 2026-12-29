package com.shoplab.catalog.architecture.persistence;

import static com.shoplab.catalog.architecture.persistence.ReactivePersistenceArchitectureRules.noJdbcOutsideFlyway;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shoplab.catalog.architecture.persistence.violations.BlockingCalls;
import com.shoplab.catalog.architecture.persistence.violations.ModuleSchemaMigrator;
import com.shoplab.catalog.architecture.persistence.violations.UsesBlockingCalls;
import com.shoplab.catalog.architecture.persistence.violations.UsesJavaSql;
import com.shoplab.catalog.architecture.persistence.violations.UsesJavaxSql;
import com.shoplab.catalog.architecture.persistence.violations.UsesJdbcClient;
import com.shoplab.catalog.architecture.persistence.violations.UsesJdbcTemplate;
import com.shoplab.catalog.architecture.persistence.violations.flyway.AllowedFlywayConfig;
import com.shoplab.catalog.architecture.persistence.violations.transitional.DatabaseConfig;
import com.shoplab.catalog.architecture.persistence.violations.transitional.LegacyJdbcAdapter;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The rule of the reactive persistence (ADR-0041, LAB-135, LAB-140) against the production code of the service and
 * against fixtures that prove it fails when it must and passes when it must: every allowed case has its forbidden twin.
 * While both persistence modes coexist the service lists its JDBC package and {@code BlockingCalls} as transitional;
 * retiring JDBC (LAB-142) turns the production check into {@code noJdbcOutsideFlyway()}.
 */
class ReactivePersistenceArchitectureTests {

    private static final List<String> TRANSITIONAL_PACKAGES = List.of("..persistence.jdbc..", "..blocking..");
    private static final List<String> TRANSITIONAL_CLASSES = List.of();
    private static final List<String> FIXTURE_CLASSES = List.of("DatabaseConfig");
    private static final List<String> FIXTURE_PACKAGES = List.of("..transitional..");

    private static JavaClasses production() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.shoplab.catalog");
        assertThat(production).as("production classes").isNotEmpty();
        return production;
    }

    private static JavaClasses fixtures(Class<?>... classes) {
        JavaClasses imported = new ClassFileImporter().importClasses(classes);
        assertThat(imported).as("the fixtures were imported").hasSize(classes.length);
        return imported;
    }

    @Test
    void productionCodeOnlyUsesJdbcInTheJdbcPackageAndTheBridge() {
        assertThatCode(() -> noJdbcOutsideFlyway(TRANSITIONAL_PACKAGES, TRANSITIONAL_CLASSES).check(production()))
                .doesNotThrowAnyException();
    }

    @Test
    void withoutTheExceptionsOnlyTheJdbcPackageAndTheBridgeFail() {
        List<String> violations = noJdbcOutsideFlyway().evaluate(production()).getFailureReport().getDetails();

        assertThat(violations).isNotEmpty().allSatisfy(line -> assertThat(line).matches(
                ".*(persistence\\.jdbc\\.Jdbc|\\.blocking\\.BlockingCalls).*"));
        // The R2DBC adapters, the use cases and the controllers are clean.
        assertThat(violations).noneMatch(line -> line.contains(".r2dbc.") || line.contains(".application.")
                || line.contains(".api.") || line.contains(".mcp."));
    }

    @ParameterizedTest(name = "{0} falla")
    @ValueSource(classes = {UsesJavaSql.class, UsesJavaxSql.class, UsesJdbcTemplate.class, UsesJdbcClient.class,
            UsesBlockingCalls.class, BlockingCalls.class})
    void failsForEveryForbiddenCase(Class<?> forbidden) {
        JavaClasses classes = fixtures(forbidden);

        assertThatThrownBy(() -> noJdbcOutsideFlyway().check(classes)).isInstanceOf(AssertionError.class);
    }

    @Test
    void failsForAClassThatDependsOnBlockingCallsWhateverTheClassItDependsOn() {
        JavaClasses classes = fixtures(UsesBlockingCalls.class, BlockingCalls.class);

        assertThatThrownBy(() -> noJdbcOutsideFlyway().check(classes))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(UsesBlockingCalls.class.getSimpleName());
    }

    @Test
    void letsFlywayAndTheModuleSchemaMigratorUseJdbc() {
        JavaClasses classes = fixtures(AllowedFlywayConfig.class, ModuleSchemaMigrator.class);

        assertThatCode(() -> noJdbcOutsideFlyway().check(classes)).doesNotThrowAnyException();
    }

    @Test
    void letsTheTransitionalClassesUseJdbcWhileBothModesCoexist() {
        JavaClasses classes = fixtures(LegacyJdbcAdapter.class, DatabaseConfig.class);

        assertThatCode(() -> noJdbcOutsideFlyway(FIXTURE_PACKAGES, FIXTURE_CLASSES).check(classes))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0} falla sin exclusiones transitorias")
    @ValueSource(classes = {LegacyJdbcAdapter.class, DatabaseConfig.class})
    void failsForTheTransitionalClassesOnceJdbcIsRetired(Class<?> transitional) {
        JavaClasses classes = fixtures(transitional);

        assertThatThrownBy(() -> noJdbcOutsideFlyway().check(classes)).isInstanceOf(AssertionError.class);
    }

    @Test
    void excludesAClassByItsNameAloneAndAPackageByItsPatternAlone() {
        JavaClasses config = fixtures(DatabaseConfig.class);
        JavaClasses adapter = fixtures(LegacyJdbcAdapter.class);

        assertThatCode(() -> noJdbcOutsideFlyway(List.of(), FIXTURE_CLASSES).check(config))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> noJdbcOutsideFlyway(List.of(), FIXTURE_CLASSES).check(adapter))
                .isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> noJdbcOutsideFlyway(List.of(), List.of()).check(config))
                .isInstanceOf(AssertionError.class);
        assertThatCode(() -> noJdbcOutsideFlyway(FIXTURE_PACKAGES, List.of()).check(adapter))
                .doesNotThrowAnyException();
    }

    @Test
    void doesNotLetTheTransitionalExceptionsHideAForbiddenCaseOutsideOfThem() {
        JavaClasses classes = fixtures(UsesJdbcTemplate.class);

        assertThatThrownBy(() -> noJdbcOutsideFlyway(TRANSITIONAL_PACKAGES, TRANSITIONAL_CLASSES).check(classes))
                .isInstanceOf(AssertionError.class);
    }
}
