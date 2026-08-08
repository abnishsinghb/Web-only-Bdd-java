package com.photon.webautomation.core.listeners;

import com.photon.webautomation.core.config.ConfigManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * BOUNDED re-run of a failed scenario.
 *
 * Use with discipline. Retries must be COUNTED AND REPORTED, never silent:
 * a blanket retry hides genuine intermittent PRODUCT defects, which are precisely
 * the class of bug most worth finding. Default retry.count is 0; it is turned on
 * per-pipeline, not per-developer.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger LOG = LogManager.getLogger(RetryAnalyzer.class);
    private static final int MAX = ConfigManager.config().retryCount();

    private int attempt = 0;

    @Override
    public boolean retry(ITestResult result) {
        if (attempt < MAX) {
            attempt++;
            LOG.warn("RETRY {}/{} for '{}' after: {}", attempt, MAX,
                    result.getName(),
                    result.getThrowable() == null ? "unknown" : result.getThrowable().getMessage());
            return true;
        }
        return false;
    }
}
