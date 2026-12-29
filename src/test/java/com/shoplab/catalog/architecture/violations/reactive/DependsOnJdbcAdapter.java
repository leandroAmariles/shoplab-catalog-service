package com.shoplab.catalog.architecture.violations.reactive;

import com.shoplab.catalog.infrastructure.persistence.jdbc.JdbcProductRepository;

/** Fixture: depends on an adapter that will be deleted with JDBC. */
public class DependsOnJdbcAdapter {

    public String name(JdbcProductRepository repository) {
        return repository.toString();
    }
}
