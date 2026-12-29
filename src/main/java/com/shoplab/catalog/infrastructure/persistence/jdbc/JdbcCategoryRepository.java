package com.shoplab.catalog.infrastructure.persistence.jdbc;

import com.shoplab.catalog.domain.CategoryRepository;
import com.shoplab.catalog.domain.ProductCategory;
import com.shoplab.catalog.infrastructure.persistence.ProductSql;
import com.shoplab.catalog.shared.infrastructure.out.blocking.BlockingCalls;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reads of the categories over JDBC, only in {@code shoplab.persistence.mode=jdbc}. Removed with LAB-142. */
@Repository
@ConditionalOnProperty(prefix = "shoplab.persistence", name = "mode", havingValue = "jdbc")
public class JdbcCategoryRepository implements CategoryRepository {

    private final JdbcClient jdbcClient;

    public JdbcCategoryRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Flux<ProductCategory> findAll() {
        return BlockingCalls.stream(() -> jdbcClient.sql(ProductSql.ALL_CATEGORIES)
                .query((rs, rowNum) -> new ProductCategory(rs.getString("name"), rs.getString("name_en")))
                .list());
    }

    @Override
    public Mono<ProductCategory> findByName(String name) {
        return BlockingCalls.call(() -> jdbcClient
                .sql("SELECT name, name_en FROM product_categories WHERE name = :name")
                .param("name", name)
                .query((rs, rowNum) -> new ProductCategory(rs.getString("name"), rs.getString("name_en")))
                .optional()
                .orElse(null));
    }
}
