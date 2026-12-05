package com.persianlearning.server;

import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

public class WP02TestRunner {

    public static void main(String[] args) {
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(
                        DiscoverySelectors.selectPackage("com.persianlearning.server"),
                        DiscoverySelectors.selectPackage("com.persianlearning.contract")
                )
                .build();

        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        launcher.registerTestExecutionListeners(listener);
        launcher.execute(request);

        TestExecutionSummary summary = listener.getSummary();
        System.out.println("WP-01 + WP-02 Tests found: " + summary.getTestsFoundCount());
        System.out.println("WP-01 + WP-02 Tests succeeded: " + summary.getTestsSucceededCount());
        System.out.println("WP-01 + WP-02 Tests failed: " + summary.getTestsFailedCount());
        summary.getFailures().forEach(failure -> {
            System.err.println("FAILURE: " + failure.getTestIdentifier().getDisplayName());
            failure.getException().printStackTrace(System.err);
        });
        if (summary.getTestsFailedCount() > 0) {
            System.exit(1);
        }
    }
}
