package com.shoplab.catalog.domain;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Read port of the products. Nothing runs until the publisher is subscribed. */
public interface ProductRepository {

    /** At most {@code limit} products ordered by id, honouring the demand of the subscriber. */
    Flux<Product> findProducts(long offset, int limit, String category, String query, Boolean inStock);

    Mono<Long> countProducts(String category, String query, Boolean inStock);

    /** Empty when there is no such product. */
    Mono<Product> findById(String productId);
}
