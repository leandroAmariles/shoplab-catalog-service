package com.shoplab.catalog.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

class ProductFilterTest {

    private static final IntFunction<String> MARKER = position -> "$" + (position + 1);

    @Test
    void withoutFiltersThereAreNoParameters() {
        ProductFilter filter = ProductFilter.of(" ", "  ", false, MARKER);

        assertThat(filter.where()).isEqualTo(" WHERE 1=1");
        assertThat(filter.params()).isEmpty();
    }

    @Test
    void numbersTheMarkersInTheOrderOfTheParameters() {
        ProductFilter filter = ProductFilter.of("toys", "one", true, MARKER);

        assertThat(filter.where()).isEqualTo(" WHERE 1=1 AND (p.category_name = $1 OR c.name_en = $2)"
                + " AND (p.product_id ILIKE $3 OR p.category_name ILIKE $4 OR c.name_en ILIKE $5) AND p.stock > 0");
        assertThat(filter.params()).containsExactly("toys", "toys", "%one%", "%one%", "%one%");
    }

    @Test
    void escapesTheWildcardsOfLike() {
        assertThat(ProductFilter.of(null, "a%_\\", null, MARKER).params()).first().isEqualTo("%a\\%\\_\\\\%");
    }

    @Test
    void usesAtMostEightWords() {
        assertThat(ProductFilter.of(null, "1 2 3 4 5 6 7 8 9 10", null, MARKER).params())
                .hasSize(24)
                .doesNotContain("%9%", "%10%");
    }
}
