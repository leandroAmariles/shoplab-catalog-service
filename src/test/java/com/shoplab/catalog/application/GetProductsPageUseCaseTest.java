package com.shoplab.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shoplab.catalog.domain.Product;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.shared.exception.BusinessException;
import com.shoplab.catalog.shared.exception.ResponseCodeEnum;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class GetProductsPageUseCaseTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final ProductRepository repository = mock(ProductRepository.class);
    private final GetProductsPageUseCase useCase = new GetProductsPageUseCase(repository);

    @ParameterizedTest(name = "page={0} size={1}")
    @CsvSource({"-1,10", "0,0", "0,201"})
    void invalidPagingNeverReachesThePort(int page, int size) {
        StepVerifier.create(useCase.execute(page, size, null, null, null))
                .expectErrorSatisfies(error -> assertThat(error).isInstanceOfSatisfying(BusinessException.class,
                        business -> assertThat(business.getErrorCode())
                                .isEqualTo(ResponseCodeEnum.INVALID_PARAMETERS)))
                .verify(TIMEOUT);

        verifyNoInteractions(repository);
    }

    @Test
    void countsOnlyAfterThePageWasRead() {
        AtomicBoolean pageRead = new AtomicBoolean();
        Product product = mock(Product.class);
        when(repository.findProducts(20L, 10, "c", "q", true))
                .thenReturn(Flux.just(product).doOnComplete(() -> pageRead.set(true)));
        when(repository.countProducts("c", "q", true))
                .thenReturn(Mono.fromSupplier(() -> pageRead.get() ? 21L : -1L));

        StepVerifier.create(useCase.execute(2, 10, "c", "q", true))
                .assertNext(page -> assertThat(page)
                        .isEqualTo(new ProductPage(List.of(product), 2, 10, 21, 3, true)))
                .expectComplete()
                .verify(TIMEOUT);
    }
}
