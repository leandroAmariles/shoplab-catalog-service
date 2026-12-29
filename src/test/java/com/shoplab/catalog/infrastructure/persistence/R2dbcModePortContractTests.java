package com.shoplab.catalog.infrastructure.persistence;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "shoplab.persistence.mode=r2dbc")
class R2dbcModePortContractTests extends CatalogPortContractTests {
}
