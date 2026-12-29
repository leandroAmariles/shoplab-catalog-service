package com.shoplab.catalog.architecture.violations.reactive;

import reactor.core.publisher.Mono;

/** Fixture: waits for a {@code Mono}. */
public class WaitsForAMono {

    public String now(Mono<String> value) {
        return value.block();
    }
}
