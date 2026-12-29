package com.shoplab.catalog.infrastructure.persistence.jdbc;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The pooled {@code DataSource} of the JDBC adapters, only in {@code shoplab.persistence.mode=jdbc}. Spring Boot does
 * not configure it by itself once a reactive {@code ConnectionFactory} exists; with it, the {@code JdbcClient} the
 * adapters use is configured as always. Removed with the adapters (LAB-142).
 */
@Configuration
@ConditionalOnProperty(prefix = "shoplab.persistence", name = "mode", havingValue = "jdbc")
@EnableConfigurationProperties(DataSourceProperties.class)
public class JdbcPersistenceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource.hikari")
    public HikariDataSource dataSource(DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }
}
