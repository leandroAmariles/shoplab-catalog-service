package com.shoplab.catalog.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.shoplab.catalog.support.TestDatabase;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * With the reactive database out of reach the service stays alive, stops being ready and answers a typed 503. It does
 * not extend the common base: Flyway needs the real database, so only the reactive URL is broken.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DatabaseUnavailableTests {

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void unreachableReactiveDatabase(DynamicPropertyRegistry registry) {
        TestDatabase.register(registry);
        registry.add("spring.r2dbc.url", () -> "r2dbc:postgresql://localhost:1/catalog");
    }

    protected WebTestClient client() {
        return WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(20))
                .build();
    }

    @Test
    void isNotReadyButStaysAlive() {
        client().get().uri("/actuator/health/readiness").exchange().expectStatus().isEqualTo(503);
        client().get().uri("/actuator/health/liveness").exchange().expectStatus().isOk();
    }

    @Test
    void readsAnswerATyped503WithoutInternalDetail() {
        for (String path : new String[] {"/api/catalog/products", "/api/catalog/products/a1",
                "/api/catalog/products/a1/stock", "/api/catalog/categories"}) {
            String body = client().get().uri(path).exchange()
                    .expectStatus().isEqualTo(503)
                    .expectBody(String.class)
                    .returnResult()
                    .getResponseBody();

            assertThat(body).contains("SLHD_CATALOG_00003").doesNotContain("SELECT", "localhost", "catalog:");
        }
    }
}
