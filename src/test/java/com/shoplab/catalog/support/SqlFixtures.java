package com.shoplab.catalog.support;

import java.util.List;
import org.springframework.r2dbc.core.DatabaseClient;

/**
 * Seeds, cleans and reads the catalog tables without {@code JdbcTemplate}: in {@code r2dbc} mode the application has
 * no {@code DataSource}. It blocks on purpose, because a test thread is not an event loop.
 *
 * <p>Parameters are positional and written as {@code $1}, {@code $2}...
 */
public final class SqlFixtures {

    private final DatabaseClient client;

    public SqlFixtures(DatabaseClient client) {
        this.client = client;
    }

    /** Runs a statement and returns the number of rows it touched. */
    public long update(String sql, Object... args) {
        return bind(client.sql(sql), args).fetch().rowsUpdated().block();
    }

    /** The first column of the single row of the query. */
    public <T> T queryForObject(String sql, Class<T> type, Object... args) {
        List<T> rows = queryForList(sql, type, args);
        if (rows.size() != 1) {
            throw new IllegalStateException("Expected one row and got " + rows.size() + " for: " + sql);
        }
        return rows.get(0);
    }

    /** The first column of every row of the query. */
    public <T> List<T> queryForList(String sql, Class<T> type, Object... args) {
        return bind(client.sql(sql), args).map((row, metadata) -> row.get(0, type)).all().collectList().block();
    }

    private static DatabaseClient.GenericExecuteSpec bind(DatabaseClient.GenericExecuteSpec spec, Object... args) {
        DatabaseClient.GenericExecuteSpec bound = spec;
        for (int index = 0; index < args.length; index++) {
            bound = args[index] == null ? bound.bindNull(index, String.class) : bound.bind(index, args[index]);
        }
        return bound;
    }
}
