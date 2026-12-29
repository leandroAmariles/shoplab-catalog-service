package com.shoplab.catalog.blockhound;

import io.opentelemetry.context.Context;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import reactor.blockhound.BlockHound;

/** Installs BlockHound once, before the first test, so that every test of the JVM runs watched. */
public class BlockHoundSessionListener implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        BlockHound.install(new CatalogBlockHoundIntegration());
        session.getLauncher().registerTestExecutionListeners(new OpenTelemetryWarmUp());
    }

    /**
     * OpenTelemetry looks up its context storage (reading jars) the first time it is used. If that first use is a
     * database driver thread, BlockHound stops it and the class stays broken for the whole JVM, so it is loaded here,
     * on the test thread, instead of allowing a blocking call.
     *
     * <p>It waits for the first child of an engine: by then Spring Boot's own test listener, notified when the engine
     * starts, has registered the wrapper that puts the trace id in the logs, which has to happen before that first use.
     */
    private static final class OpenTelemetryWarmUp implements TestExecutionListener {

        @Override
        public void executionStarted(TestIdentifier identifier) {
            if (identifier.getParentIdObject().isPresent()) {
                Context.current();
            }
        }
    }
}
