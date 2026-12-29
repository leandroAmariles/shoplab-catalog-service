package com.shoplab.catalog.architecture.violations.domain;

import reactor.core.publisher.Mono;

/** Fixture: a domain type that only names a publisher, which the rule of the plain domain allows. */
public interface MonoInDomain {

    Mono<String> find(String id);
}
