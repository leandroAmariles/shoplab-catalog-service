package com.shoplab.catalog.shared.config;

import com.shoplab.catalog.shared.filter.CorrelationFilter;
import io.micrometer.context.ContextRegistry;
import io.micrometer.context.integration.Slf4jThreadLocalAccessor;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

/**
 * Copies the {@code requestId} that {@link CorrelationFilter} leaves in the Reactor context into the MDC of whichever
 * thread runs each operator, including the threads of the database driver (needs
 * {@code spring.reactor.context-propagation=auto}).
 */
@Configuration
public class ReactorContextConfig {

    @PostConstruct
    public void registerMdcAccessor() {
        ContextRegistry.getInstance()
                .registerThreadLocalAccessor(new Slf4jThreadLocalAccessor(CorrelationFilter.CORRELATION_ID_MDC_KEY));
    }
}
