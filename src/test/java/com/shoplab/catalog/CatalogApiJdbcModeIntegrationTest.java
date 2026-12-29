package com.shoplab.catalog;

import org.springframework.test.context.TestPropertySource;

/** The same API and MCP cases over the JDBC adapters. */
@TestPropertySource(properties = "shoplab.persistence.mode=jdbc")
class CatalogApiJdbcModeIntegrationTest extends CatalogApiIntegrationTest {
}
