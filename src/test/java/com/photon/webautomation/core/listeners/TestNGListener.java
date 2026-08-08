package com.photon.webautomation.core.listeners;

import com.photon.webautomation.core.config.ConfigManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.time.Duration;
import java.time.Instant;

/**
 * Suite level telemetry. Deliberately thin - Cucumber's own plugins own the
 * per-scenario reporting; this exists for the run banner and the summary line
 * that gets posted to the team channel.
 */
public class TestNGListener implements ITestListener, ISuiteListener {

    private static final Logger LOG = LogManager.getLogger(TestNGListener.class);
    private Instant start;

    @Override
    public void onStart(ISuite suite) {
        start = Instant.now();
        var cfg = ConfigManager.config();
        LOG.info("==============================================================");
        LOG.info(" SUITE   : {}", suite.getName());
        LOG.info(" ENV     : {}   BASE URL : {}", cfg.env(), safe(cfg::baseUrl));
        LOG.info(" BROWSER : {}   MODE     : {}   HEADLESS : {}",
                cfg.browser(), cfg.executionMode(), cfg.headless());
        LOG.info(" THREADS : {}", suite.getXmlSuite().getThreadCount());
        LOG.info("==============================================================");
    }

    @Override
    public void onFinish(ISuite suite) {
        LOG.info("SUITE FINISHED in {}s", Duration.between(start, Instant.now()).toSeconds());
    }

    @Override
    public void onFinish(ITestContext context) {
        LOG.info("RESULTS | passed={} failed={} skipped={}",
                context.getPassedTests().size(),
                context.getFailedTests().size(),
                context.getSkippedTests().size());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        LOG.error("FAILED: {}", result.getName(), result.getThrowable());
    }

    private static String safe(java.util.function.Supplier<String> s) {
        try {
            return s.get();
        } catch (RuntimeException e) {
            return "<not set>";
        }
    }
}
