package com.shoplab.catalog.infrastructure.persistence.jdbc;

import com.shoplab.catalog.domain.Product;
import com.shoplab.catalog.domain.ProductDimensions;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.infrastructure.persistence.ProductFilter;
import com.shoplab.catalog.infrastructure.persistence.ProductSql;
import com.shoplab.catalog.shared.infrastructure.out.blocking.BlockingCalls;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reads of the catalog over JDBC, only in {@code shoplab.persistence.mode=jdbc}. Removed with LAB-142. */
@Repository
@ConditionalOnProperty(prefix = "shoplab.persistence", name = "mode", havingValue = "jdbc")
public class JdbcProductRepository implements ProductRepository {

    private final JdbcClient jdbcClient;

    public JdbcProductRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Flux<Product> findProducts(long offset, int limit, String category, String query, Boolean inStock) {
        return BlockingCalls.stream(() -> {
            ProductFilter filter = ProductFilter.of(category, query, inStock, position -> "?");
            List<Object> params = new ArrayList<>(filter.params());
            params.add(limit);
            params.add(offset);
            return jdbcClient
                    .sql(ProductSql.COLUMNS + ProductSql.FROM + filter.where()
                            + " ORDER BY p.product_id ASC LIMIT ? OFFSET ?")
                    .params(params)
                    .query((rs, rowNum) -> toProduct(rs))
                    .list();
        });
    }

    @Override
    public Mono<Long> countProducts(String category, String query, Boolean inStock) {
        return BlockingCalls.call(() -> {
            ProductFilter filter = ProductFilter.of(category, query, inStock, position -> "?");
            return jdbcClient
                    .sql("SELECT count(*) " + ProductSql.FROM + filter.where())
                    .params(filter.params())
                    .query(Long.class)
                    .single();
        });
    }

    @Override
    public Mono<Product> findById(String productId) {
        return BlockingCalls.call(() -> jdbcClient
                .sql(ProductSql.COLUMNS + ProductSql.FROM + " WHERE p.product_id = ?")
                .param(productId)
                .query((rs, rowNum) -> toProduct(rs))
                .optional()
                .orElse(null));
    }

    private static Product toProduct(ResultSet rs) throws SQLException {
        return new Product(
                rs.getString("product_id"),
                rs.getString("category_name"),
                rs.getString("name_en"),
                rs.getObject("name_length", Integer.class),
                rs.getObject("description_length", Integer.class),
                rs.getObject("photos_count", Integer.class),
                rs.getObject("weight_g", Integer.class),
                new ProductDimensions(
                        rs.getObject("length_cm", Integer.class),
                        rs.getObject("height_cm", Integer.class),
                        rs.getObject("width_cm", Integer.class)),
                rs.getBigDecimal("reference_price"),
                rs.getInt("stock"),
                rs.getTimestamp("updated_at").toInstant());
    }
}
