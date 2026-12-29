package com.shoplab.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shoplab.catalog.domain.CategoryRepository;
import com.shoplab.catalog.domain.ProductCategory;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.shared.exception.BusinessException;
import com.shoplab.catalog.shared.exception.ResponseCodeEnum;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class ReadProductUseCasesTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final ProductRepository repository = mock(ProductRepository.class);

    @Test
    void aBlankIdNeverReachesThePort() {
        StepVerifier.create(new GetProductDetailUseCase(repository).execute(" "))
                .expectErrorMessage("Product ID cannot be empty")
                .verify(TIMEOUT);

        verifyNoInteractions(repository);
    }

    @Test
    void anUnknownProductIsNotFoundForDetailAndStock() {
        when(repository.findById("x")).thenReturn(Mono.empty());

        for (Mono<?> read : List.of(new GetProductDetailUseCase(repository).execute("x"),
                new GetProductStockUseCase(repository).execute("x"))) {
            StepVerifier.create(read)
                    .expectErrorSatisfies(error -> assertThat(error).isInstanceOfSatisfying(BusinessException.class,
                            business -> assertThat(business.getErrorCode())
                                    .isEqualTo(ResponseCodeEnum.PRODUCT_NOT_FOUND))
                            .hasMessage("Producto con ID x no encontrado"))
                    .verify(TIMEOUT);
        }
    }

    @Test
    void categoriesAreGatheredInTheOrderOfThePort() {
        CategoryRepository categories = mock(CategoryRepository.class);
        ProductCategory first = new ProductCategory("a", null);
        ProductCategory second = new ProductCategory("b", "bee");
        when(categories.findAll()).thenReturn(Flux.just(first, second));

        StepVerifier.create(new GetCategoriesUseCase(categories).execute())
                .expectNext(List.of(first, second))
                .expectComplete()
                .verify(TIMEOUT);
    }
}
