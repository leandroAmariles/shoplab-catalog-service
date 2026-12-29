package com.shoplab.catalog.architecture.violations.reactive;

import reactor.core.publisher.Flux;

/** Fixture: waits for a {@code Flux}. */
public class WaitsForAFlux {

    public String last(Flux<String> values) {
        return values.blockLast();
    }
}
