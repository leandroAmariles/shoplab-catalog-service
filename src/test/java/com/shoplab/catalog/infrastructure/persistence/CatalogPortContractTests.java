package com.shoplab.catalog.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.shoplab.catalog.domain.CategoryRepository;
import com.shoplab.catalog.domain.Product;
import com.shoplab.catalog.domain.ProductCategory;
import com.shoplab.catalog.domain.ProductDimensions;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.support.ReactivePersistenceIntegrationTestBase;
import com.shoplab.catalog.support.SqlFixtures;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.test.StepVerifier;

/** The read ports behave the same with both adapters: each subclass runs these cases in one persistence mode. */
abstract class CatalogPortContractTests extends ReactivePersistenceIntegrationTestBase {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Instant UPDATED_AT = Instant.parse("2026-11-26T12:34:56.123456Z");

    @Autowired
    private ProductRepository products;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private SqlFixtures sql;

    @BeforeEach
    void seed() {
        sql.update("TRUNCATE products, product_categories, sellers");
        sql.update("INSERT INTO product_categories VALUES ('relogios_presentes', 'watches_gifts'),"
                + " ('perfumaria', NULL)");
        sql.update("INSERT INTO products (product_id, category_name, name_length, description_length, photos_count,"
                + " weight_g, length_cm, height_cm, width_cm, reference_price, stock, updated_at) VALUES"
                + " ('c3', 'perfumaria', 10, 20, 3, 100, 1, 2, 3, 10.00, 4, '2026-11-26T12:34:56.123456Z'),"
                + " ('a1', 'relogios_presentes', 40, 287, 1, 200, 4, 5, 6, 99.90, 7, '2026-11-26T12:34:56.123456Z'),"
                + " ('b2', 'relogios_presentes', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0,"
                + " '2026-11-26T12:34:56.123456Z'),"
                + " ('d%4', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, now()),"
                + " ('e\\5', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, now()),"
                + " ('f''6', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, now())");
    }

    private void assertIds(long offset, int limit, String category, String query, Boolean inStock, String... ids) {
        StepVerifier.create(products.findProducts(offset, limit, category, query, inStock)
                        .map(Product::productId)
                        .collectList())
                .assertNext(found -> assertThat(found).containsExactly(ids))
                .expectComplete()
                .verify(TIMEOUT);
    }

    private void assertCount(String category, String query, Boolean inStock, long expected) {
        StepVerifier.create(products.countProducts(category, query, inStock))
                .expectNext(expected)
                .expectComplete()
                .verify(TIMEOUT);
    }

    @Test
    void pagesAreOrderedByProductIdWithoutOverlap() {
        assertIds(0, 3, null, null, null, "a1", "b2", "c3");
        assertIds(3, 3, null, null, null, "d%4", "e\\5", "f'6");
        assertCount(null, null, null, 6);
    }

    @Test
    void aPageFarBeyondTheEndIsEmpty() {
        assertIds(2_000_000_000L * 200, 200, null, null, null);
        assertCount(null, null, null, 6);
    }

    static List<Arguments> searches() {
        return List.of(
                Arguments.of("relogios_presentes", null, null, List.of("a1", "b2")),
                Arguments.of("watches_gifts", null, null, List.of("a1", "b2")),
                Arguments.of("perfumaria", null, null, List.of("c3")),
                Arguments.of(" ", " ", false, List.of("a1", "b2", "c3", "d%4", "e\\5", "f'6")),
                Arguments.of(null, "watches gifts", null, List.of("a1", "b2")),
                Arguments.of(null, "watches a1", null, List.of("a1")),
                Arguments.of(null, "WATCHES", true, List.of("a1")),
                Arguments.of("perfumaria", "watches", null, List.of()),
                Arguments.of(null, "a1 a1 a1 a1 a1 a1 a1 a1 nothing", null, List.of("a1")),
                Arguments.of(null, "a1 a1 a1 a1 a1 a1 a1 nothing", null, List.of()),
                Arguments.of(null, "%", null, List.of("d%4")),
                // A wildcard _ would also match c3; as text it only matches the categories that carry one.
                Arguments.of(null, "_", null, List.of("a1", "b2")),
                Arguments.of(null, "\\", null, List.of("e\\5")),
                Arguments.of(null, "'", null, List.of("f'6")),
                Arguments.of("x' OR '1'='1", null, null, List.of()));
    }

    @ParameterizedTest(name = "category={0} query={1} inStock={2}")
    @MethodSource("searches")
    void filtersAndCountsTheSameRows(String category, String query, Boolean inStock, List<String> ids) {
        assertIds(0, 200, category, query, inStock, ids.toArray(String[]::new));
        assertCount(category, query, inStock, ids.size());
    }

    @Test
    void readsEveryColumnAndKeepsTheScaleOfThePrice() {
        StepVerifier.create(products.findById("a1"))
                .expectNext(new Product("a1", "relogios_presentes", "watches_gifts", 40, 287, 1, 200,
                        new ProductDimensions(4, 5, 6), new BigDecimal("99.90"), 7, UPDATED_AT))
                .expectComplete()
                .verify(TIMEOUT);
    }

    @Test
    void readsNullColumnsAsNullAndNeverAsZero() {
        StepVerifier.create(products.findProducts(1, 1, null, null, null))
                .expectNext(new Product("b2", "relogios_presentes", "watches_gifts", null, null, null, null,
                        new ProductDimensions(null, null, null), null, 0, UPDATED_AT))
                .expectComplete()
                .verify(TIMEOUT);
    }

    @Test
    void anUnknownProductOrCategoryIsEmpty() {
        StepVerifier.create(products.findById("missing")).expectComplete().verify(TIMEOUT);
        StepVerifier.create(categories.findByName("missing")).expectComplete().verify(TIMEOUT);
    }

    @Test
    void listsTheCategoriesByNameAndFindsOne() {
        ProductCategory perfume = new ProductCategory("perfumaria", null);
        ProductCategory watches = new ProductCategory("relogios_presentes", "watches_gifts");

        StepVerifier.create(categories.findAll()).expectNext(perfume, watches).expectComplete().verify(TIMEOUT);
        StepVerifier.create(categories.findByName("perfumaria")).expectNext(perfume).expectComplete()
                .verify(TIMEOUT);
    }
}
