package com.shoplab.catalog.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** In {@code jdbc} mode the readiness still follows the reactive URL, although the reads do not use it (D-6). */
@TestPropertySource(properties = "shoplab.persistence.mode=jdbc")
class DatabaseUnavailableJdbcModeTests extends DatabaseUnavailableTests {

    @Test
    @Override
    void readsAnswerATyped503WithoutInternalDetail() {
        client().get().uri("/api/catalog/categories").exchange().expectStatus().isOk();
    }
}
