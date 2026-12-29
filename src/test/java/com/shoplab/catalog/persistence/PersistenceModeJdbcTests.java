package com.shoplab.catalog.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.shoplab.catalog.domain.CategoryRepository;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.infrastructure.persistence.jdbc.JdbcCategoryRepository;
import com.shoplab.catalog.infrastructure.persistence.jdbc.JdbcProductRepository;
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
import org.springframework.test.web.reactive.server.WebTestClient;

/** With {@code jdbc}, in any letter case, the JDBC adapters and their pool serve the ports. */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "shoplab.persistence.mode=JDBC",
        "management.endpoint.health.show-components=always"
})
class PersistenceModeJdbcTests extends ReactivePersistenceIntegrationTestBase {

    @Autowired
    private ApplicationContext context;

    @LocalServerPort
    private int port;

    @Test
    void theJdbcAdaptersServeThePorts() {
        assertThat(context.getBean(ProductRepository.class)).isInstanceOf(JdbcProductRepository.class);
        assertThat(context.getBean(CategoryRepository.class)).isInstanceOf(JdbcCategoryRepository.class);
        assertThat(context.getBeansOfType(DataSource.class)).hasSize(1);
    }

    @Test
    void theHealthWatchesTheJdbcPool() {
        WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build()
                .get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.components.db.status").isEqualTo("UP")
                .jsonPath("$.components.r2dbc.status").isEqualTo("UP");
    }

    @Test
    void theActiveModeIsInTheStartLog(CapturedOutput output) throws Exception {
        context.getBean("persistenceModeLogger", ApplicationRunner.class).run(new DefaultApplicationArguments());

        assertThat(output.getAll()).contains("Persistence mode: jdbc");
    }
}
