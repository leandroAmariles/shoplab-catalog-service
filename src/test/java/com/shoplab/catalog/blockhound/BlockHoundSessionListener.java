package com.shoplab.catalog.blockhound;

import io.opentelemetry.context.Context;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.OpenTelemetryEventPublisherBeansApplicationListener;
import reactor.blockhound.BlockHound;

/** Installs BlockHound once, before the first test, so that every test of the JVM runs watched. */
public class BlockHoundSessionListener implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        // OpenTelemetry looks up its context storage (reading jars) the first time it is used. If that first use is a
        // database driver thread, BlockHound stops it and the class stays broken for the whole JVM, so it is loaded
        // here instead of allowing a blocking call. Spring Boot's wrapper, which puts the trace id in the logs, has to
        // be registered before that first use.
        OpenTelemetryEventPublisherBeansApplicationListener.addWrapper();
        Context.current();
        BlockHound.install(new CatalogBlockHoundIntegration());
    }
}
