package com.shoplab.catalog.persistence;

import org.springframework.test.context.TestPropertySource;

/** The same over an empty database in {@code jdbc} mode. */
@TestPropertySource(properties = "shoplab.persistence.mode=jdbc")
class FlywayBeforePoolJdbcModeTests extends FlywayBeforePoolTests {
}
