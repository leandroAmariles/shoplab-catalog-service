package com.shoplab.catalog.persistence;

import com.shoplab.catalog.support.TestDatabase;
import io.r2dbc.spi.Connection;
import io.r2dbc.spi.ConnectionFactory;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/** With the database up and every pooled connection taken, a read answers the typed 503. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.r2dbc.pool.max-size=1",
        "spring.r2dbc.pool.initial-size=1",
        "spring.r2dbc.pool.max-acquire-time=300ms"
})
class PoolExhaustedTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ConnectionFactory connections;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        TestDatabase.register(registry);
    }

    @Test
    void aReadWithoutAFreeConnectionIsUnavailable() {
        WebTestClient client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .responseTimeout(TIMEOUT)
                .build();
        Connection held = Mono.<Connection>from(connections.create()).block(TIMEOUT);
        try {
            client.get().uri("/api/catalog/categories").exchange()
                    .expectStatus().isEqualTo(503)
                    .expectBody().jsonPath("$.code").isEqualTo("SLHD_CATALOG_00003");
        } finally {
            Mono.from(held.close()).block(TIMEOUT);
        }
        client.get().uri("/api/catalog/categories").exchange().expectStatus().isOk();
    }
}
