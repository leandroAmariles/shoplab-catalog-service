package com.shoplab.catalog.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** One throwaway PostgreSQL for the whole test JVM, same image as the local compose and dev. */
public final class TestDatabase {

    private static final DockerImageName IMAGE = DockerImageName.parse("pgvector/pgvector:0.8.7-pg16")
            .asCompatibleSubstituteFor("postgres");

    /** Every cached application context keeps its own pool against this one server. */
    private static final int MAX_CONNECTIONS = 300;

    private static PostgreSQLContainer container;

    private TestDatabase() {
    }

    public static synchronized PostgreSQLContainer instance() {
        if (container == null) {
            container = new PostgreSQLContainer(IMAGE);
            container.withCommand("postgres", "-c", "max_connections=" + MAX_CONNECTIONS);
            container.start();
        }
        return container;
    }

    /**
     * Points the application (R2DBC), Flyway and the JDBC adapters to the throwaway database. Tests that need another
     * URL (an unreachable or an empty database) use it and then override the one they need.
     */
    public static void register(DynamicPropertyRegistry registry) {
        registry.add("spring.r2dbc.url", () -> r2dbcUrl(instance().getDatabaseName()));
        registry.add("spring.r2dbc.username", () -> instance().getUsername());
        registry.add("spring.r2dbc.password", () -> instance().getPassword());
        registry.add("spring.flyway.url", () -> instance().getJdbcUrl());
        registry.add("spring.flyway.user", () -> instance().getUsername());
        registry.add("spring.flyway.password", () -> instance().getPassword());
        registerJdbc(registry);
    }

    /** Points {@code spring.datasource.*} (the {@code jdbc} mode). The SQL of the catalog names no schema. */
    public static void registerJdbc(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> instance().getJdbcUrl() + "&currentSchema=catalog");
        registry.add("spring.datasource.username", () -> instance().getUsername());
        registry.add("spring.datasource.password", () -> instance().getPassword());
    }

    public static String r2dbcUrl(String database) {
        return "r2dbc:postgresql://%s:%d/%s".formatted(
                instance().getHost(), instance().getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT), database);
    }
}
