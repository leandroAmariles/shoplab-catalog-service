package com.shoplab.catalog.infrastructure.persistence.r2dbc;

import com.shoplab.catalog.domain.Product;
import com.shoplab.catalog.domain.ProductDimensions;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.infrastructure.persistence.ProductFilter;
import com.shoplab.catalog.infrastructure.persistence.ProductSql;
import io.r2dbc.spi.Readable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reads of the catalog over R2DBC. Every value that comes from a request travels as a bind parameter. */
@Repository
@ConditionalOnProperty(prefix = "shoplab.persistence", name = "mode", havingValue = "r2dbc", matchIfMissing = true)
public class R2dbcProductRepository implements ProductRepository {

    private static final IntFunction<String> MARKER = position -> "$" + (position + 1);

    private final DatabaseClient client;

    public R2dbcProductRepository(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Flux<Product> findProducts(long offset, int limit, String category, String query, Boolean inStock) {
        return Flux.defer(() -> {
            ProductFilter filter = ProductFilter.of(category, query, inStock, MARKER);
            List<Object> params = new ArrayList<>(filter.params());
            params.add(limit);
            params.add(offset);
            String sql = ProductSql.COLUMNS + ProductSql.FROM + filter.where()
                    + " ORDER BY p.product_id ASC LIMIT " + MARKER.apply(params.size() - 2)
                    + " OFFSET " + MARKER.apply(params.size() - 1);
            return bind(sql, params).map(R2dbcProductRepository::toProduct).all();
        });
    }

    @Override
    public Mono<Long> countProducts(String category, String query, Boolean inStock) {
        return Mono.defer(() -> {
            ProductFilter filter = ProductFilter.of(category, query, inStock, MARKER);
            return bind("SELECT count(*) " + ProductSql.FROM + filter.where(), filter.params())
                    .map(row -> Objects.requireNonNull(row.get(0, Long.class)))
                    .one();
        });
    }

    @Override
    public Mono<Product> findById(String productId) {
        return Mono.defer(() -> bind(ProductSql.COLUMNS + ProductSql.FROM + " WHERE p.product_id = $1",
                List.of(productId))
                .map(R2dbcProductRepository::toProduct)
                .one());
    }

    private DatabaseClient.GenericExecuteSpec bind(String sql, List<Object> params) {
        DatabaseClient.GenericExecuteSpec spec = client.sql(sql);
        for (int position = 0; position < params.size(); position++) {
            spec = spec.bind(position, params.get(position));
        }
        return spec;
    }

    private static Product toProduct(Readable row) {
        return new Product(
                row.get("product_id", String.class),
                row.get("category_name", String.class),
                row.get("name_en", String.class),
                row.get("name_length", Integer.class),
                row.get("description_length", Integer.class),
                row.get("photos_count", Integer.class),
                row.get("weight_g", Integer.class),
                new ProductDimensions(
                        row.get("length_cm", Integer.class),
                        row.get("height_cm", Integer.class),
                        row.get("width_cm", Integer.class)),
                row.get("reference_price", BigDecimal.class),
                Objects.requireNonNull(row.get("stock", Integer.class)),
                Objects.requireNonNull(row.get("updated_at", OffsetDateTime.class)).toInstant());
    }
}
