package com.shoplab.catalog.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.shoplab.catalog.support.TestDatabase;
import io.micrometer.core.instrument.MeterRegistry;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Over an empty database the tables are created before the first reactive connection is opened. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class FlywayBeforePoolTests {

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private DatabaseClient client;

    @DynamicPropertySource
    static void emptyDatabase(DynamicPropertyRegistry registry) throws SQLException {
        PostgreSQLContainer postgres = TestDatabase.instance();
        String database = "flyway_first_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = postgres.createConnection("");
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + database);
        }
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s".formatted(postgres.getHost(),
                postgres.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT), database);
        TestDatabase.register(registry);
        registry.add("spring.r2dbc.url", () -> TestDatabase.r2dbcUrl(database));
        registry.add("spring.flyway.url", () -> jdbcUrl);
        registry.add("spring.datasource.url", () -> jdbcUrl + "?currentSchema=catalog");
    }

    private double gauge(String name) {
        return meters.get(name).gauge().value();
    }

    @Test
    void theSchemaIsThereWhenTheFirstReactiveConnectionOpens() {
        assertThat(gauge("r2dbc.pool.allocated")).as("connections opened while the context was created").isZero();

        assertThat(client.sql("SELECT table_name FROM information_schema.tables WHERE table_schema = 'catalog'")
                .map(row -> row.get(0, String.class))
                .all()
                .collectList()
                .block(Duration.ofSeconds(10)))
                .contains("products", "product_categories", "sellers", "flyway_schema_history");
        assertThat(gauge("r2dbc.pool.allocated")).as("the first use opens the pool").isPositive();
    }
}
