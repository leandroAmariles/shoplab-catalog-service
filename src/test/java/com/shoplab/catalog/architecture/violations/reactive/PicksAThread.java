package com.shoplab.catalog.architecture.violations.reactive;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** Fixture: moves work to another scheduler. */
public class PicksAThread {

    public Mono<String> elsewhere(Mono<String> value) {
        return value.subscribeOn(Schedulers.boundedElastic());
    }
}
