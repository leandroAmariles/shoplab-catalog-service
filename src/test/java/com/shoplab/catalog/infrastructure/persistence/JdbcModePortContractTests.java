package com.shoplab.catalog.infrastructure.persistence;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "shoplab.persistence.mode=jdbc")
class JdbcModePortContractTests extends CatalogPortContractTests {
}
