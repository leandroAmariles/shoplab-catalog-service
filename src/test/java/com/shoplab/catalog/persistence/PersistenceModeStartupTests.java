package com.shoplab.catalog.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shoplab.catalog.CatalogServiceApplication;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

/**
 * An invalid {@code shoplab.persistence.mode} stops the real application before any bean is created. Every URL and
 * credential goes as a command line argument, the highest precedence, and points where nobody listens: the start can
 * never reach a database of whoever runs the tests, whatever their environment variables say.
 */
class PersistenceModeStartupTests {

    @ParameterizedTest(name = "mode [{0}]")
    @ValueSource(strings = {"other", "", "Hibernate"})
    void anInvalidModeStopsTheStartWithAMessageThatNamesTheProperty(String mode) {
        SpringApplicationBuilder application = new SpringApplicationBuilder(CatalogServiceApplication.class)
                .web(WebApplicationType.NONE);

        assertThatThrownBy(() -> application.run(unreachableDatabase(mode)))
                .satisfies(error -> {
                    StringBuilder chain = new StringBuilder();
                    for (Throwable cause = error; cause != null; cause = cause.getCause()) {
                        chain.append(cause.getMessage()).append('\n');
                    }
                    assertThat(chain.toString())
                            .contains("shoplab.persistence.mode must be 'jdbc' or 'r2dbc'", "'" + mode + "'")
                            .doesNotContain("ProductRepository");
                });
    }

    private static String[] unreachableDatabase(String mode) {
        return new String[] {
            "--shoplab.persistence.mode=" + mode,
            "--spring.r2dbc.url=r2dbc:postgresql://localhost:1/catalog",
            "--spring.r2dbc.username=nobody",
            "--spring.r2dbc.password=nothing",
            "--spring.datasource.url=jdbc:postgresql://localhost:1/catalog",
            "--spring.datasource.username=nobody",
            "--spring.datasource.password=nothing",
            "--spring.flyway.url=jdbc:postgresql://localhost:1/catalog",
            "--spring.flyway.user=nobody",
            "--spring.flyway.password=nothing"
        };
    }
}
