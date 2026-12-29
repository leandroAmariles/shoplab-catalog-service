package com.shoplab.catalog.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.shoplab.catalog.domain.CategoryRepository;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.infrastructure.persistence.jdbc.JdbcCategoryRepository;
import com.shoplab.catalog.infrastructure.persistence.jdbc.JdbcProductRepository;
import com.shoplab.catalog.infrastructure.persistence.r2dbc.R2dbcCategoryRepository;
import com.shoplab.catalog.infrastructure.persistence.r2dbc.R2dbcProductRepository;
import com.shoplab.catalog.support.ReactivePersistenceIntegrationTestBase;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Without {@code shoplab.persistence.mode} the service reads over R2DBC and no JDBC bean exists. */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "management.endpoint.health.show-components=always")
class PersistenceModeR2dbcTests extends ReactivePersistenceIntegrationTestBase {

    @Autowired
    private ApplicationContext context;

    @LocalServerPort
    private int port;

    @Test
    void theReactiveAdaptersServeThePortsByDefault() {
        assertThat(context.getBean(ProductRepository.class)).isInstanceOf(R2dbcProductRepository.class);
        assertThat(context.getBean(CategoryRepository.class)).isInstanceOf(R2dbcCategoryRepository.class);
    }

    @Test
    void noJdbcAdapterDataSourceOrJdbcClientExists() {
        assertThat(context.getBeansOfType(JdbcProductRepository.class)).isEmpty();
        assertThat(context.getBeansOfType(JdbcCategoryRepository.class)).isEmpty();
        assertThat(context.getBeansOfType(DataSource.class)).isEmpty();
        assertThat(context.getBeansOfType(JdbcClient.class)).isEmpty();
    }

    @Test
    void theHealthHasNoJdbcComponent() {
        WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build()
                .get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.components.r2dbc.status").isEqualTo("UP")
                .jsonPath("$.components.db").doesNotExist();
    }

    @Test
    void theActiveModeIsInTheStartLog(CapturedOutput output) throws Exception {
        // A cached context may have been started by another class, so the same runner bean is run again.
        context.getBean("persistenceModeLogger", ApplicationRunner.class).run(new DefaultApplicationArguments());

        assertThat(output.getAll()).contains("Persistence mode: r2dbc");
    }
}
