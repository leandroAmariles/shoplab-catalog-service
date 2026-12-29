package com.shoplab.catalog.domain;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Read port of the product categories. Nothing runs until the publisher is subscribed. */
public interface CategoryRepository {

    /** Every category, ordered by name. */
    Flux<ProductCategory> findAll();

    /** Empty when there is no such category. */
    Mono<ProductCategory> findByName(String name);
}
