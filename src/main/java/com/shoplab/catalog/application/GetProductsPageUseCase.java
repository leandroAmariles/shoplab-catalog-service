package com.shoplab.catalog.application;

import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.shared.exception.BusinessException;
import com.shoplab.catalog.shared.exception.ResponseCodeEnum;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class GetProductsPageUseCase {

    private final ProductRepository productRepository;

    public GetProductsPageUseCase(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /** The page is read first and counted after, so a request never holds two connections at once. */
    public Mono<ProductPage> execute(int page, int size, String category, String query, Boolean inStock) {
        if (page < 0 || size < 1 || size > 200) {
            return Mono.error(new BusinessException(ResponseCodeEnum.INVALID_PARAMETERS,
                    "Parametros de paginacion invalidos: page >= 0, 1 <= size <= 200"));
        }

        long offset = (long) page * size;
        return productRepository.findProducts(offset, size, category, query, inStock)
                .collectList()
                .flatMap(products -> productRepository.countProducts(category, query, inStock)
                        .map(total -> ProductPage.of(products, page, size, total)));
    }
}
