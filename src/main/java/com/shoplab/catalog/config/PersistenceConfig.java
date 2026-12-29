package com.shoplab.catalog.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Which persistence mode the service runs in. */
@Configuration
@EnableConfigurationProperties(PersistenceProperties.class)
public class PersistenceConfig {

    private static final Logger LOG = LoggerFactory.getLogger(PersistenceConfig.class);

    /**
     * Rejects an invalid {@code shoplab.persistence.mode} before any bean exists. Left to the properties bean alone, the
     * start would fail first on a use case that finds no repository, and the message would not name the property.
     */
    @Bean
    static BeanFactoryPostProcessor persistenceModeValidator(Environment environment) {
        return beanFactory -> Binder.get(environment).bindOrCreate("shoplab.persistence", PersistenceProperties.class);
    }

    /** Writes the persistence mode once the application is up, so an operator sees which adapters read the catalog. */
    @Bean
    ApplicationRunner persistenceModeLogger(PersistenceProperties persistence) {
        return arguments -> LOG.info("Persistence mode: {}", persistence.mode());
    }
}
