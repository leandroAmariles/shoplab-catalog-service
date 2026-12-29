package com.shoplab.catalog.infrastructure.persistence.r2dbc;

import com.shoplab.catalog.domain.CategoryRepository;
import com.shoplab.catalog.domain.ProductCategory;
import com.shoplab.catalog.infrastructure.persistence.ProductSql;
import io.r2dbc.spi.Readable;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reads of the categories over R2DBC. */
@Repository
@ConditionalOnProperty(prefix = "shoplab.persistence", name = "mode", havingValue = "r2dbc", matchIfMissing = true)
public class R2dbcCategoryRepository implements CategoryRepository {

    private final DatabaseClient client;

    public R2dbcCategoryRepository(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Flux<ProductCategory> findAll() {
        return client.sql(ProductSql.ALL_CATEGORIES).map(R2dbcCategoryRepository::toCategory).all();
    }

    @Override
    public Mono<ProductCategory> findByName(String name) {
        return Mono.defer(() -> client.sql("SELECT name, name_en FROM product_categories WHERE name = $1")
                .bind(0, name)
                .map(R2dbcCategoryRepository::toCategory)
                .one());
    }

    private static ProductCategory toCategory(Readable row) {
        return new ProductCategory(row.get("name", String.class), row.get("name_en", String.class));
    }
}
