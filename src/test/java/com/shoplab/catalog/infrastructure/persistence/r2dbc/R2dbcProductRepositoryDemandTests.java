package com.shoplab.catalog.infrastructure.persistence.r2dbc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.support.ReactivePersistenceIntegrationTestBase;
import com.shoplab.catalog.support.SqlFixtures;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import reactor.test.StepVerifier;

/** The listing honours the demand of its subscriber and gives the connection back when it ends in any way. */
class R2dbcProductRepositoryDemandTests extends ReactivePersistenceIntegrationTestBase {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Autowired
    private ProductRepository products;

    @Autowired
    private SqlFixtures sql;

    @Autowired
    private MeterRegistry meters;

    @BeforeEach
    void seed() {
        sql.update("TRUNCATE products, product_categories, sellers");
        sql.update("INSERT INTO products (product_id, stock) VALUES ('a1', 1), ('b2', 2), ('c3', 3), ('d4', 4)");
    }

    private double acquired() {
        return meters.get("r2dbc.pool.acquired").gauge().value();
    }

    private void assertNoConnectionInUse() {
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(acquired()).isZero());
    }

    @Test
    void emitsOnlyWhatIsRequestedAndCancellingFreesTheConnection() {
        StepVerifier.create(products.findProducts(0, 200, null, null, null), 0)
                .expectSubscription()
                .expectNoEvent(Duration.ofMillis(300))
                .thenRequest(1)
                .assertNext(product -> assertThat(product.productId()).isEqualTo("a1"))
                .expectNoEvent(Duration.ofMillis(300))
                .then(() -> assertThat(acquired()).isEqualTo(1))
                .thenCancel()
                .verify(TIMEOUT);

        assertNoConnectionInUse();
    }

    @Test
    void aFailedQueryFreesTheConnectionToo() {
        sql.update("ALTER TABLE products RENAME TO products_gone");
        try {
            StepVerifier.create(products.findProducts(0, 10, null, null, null))
                    .expectError(DataAccessException.class)
                    .verify(TIMEOUT);
        } finally {
            sql.update("ALTER TABLE products_gone RENAME TO products");
        }

        assertNoConnectionInUse();
    }
}
