package com.photon.webautomation.utils;

import com.photon.webautomation.constants.FrameworkConstants;
import com.photon.webautomation.core.driver.DriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Two outputs from one capture:
 *   - bytes, attached to the Cucumber/Allure report (what a reviewer actually reads)
 *   - a file on disk, published as a CI artefact (what you keep for the audit trail)
 */
public final class ScreenshotUtils {

    private static final Logger LOG = LogManager.getLogger(ScreenshotUtils.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private ScreenshotUtils() {
    }

    public static byte[] captureBytes() {
        if (!DriverManager.isInitialised()) {
            return new byte[0];
        }
        try {
            return ((TakesScreenshot) DriverManager.get()).getScreenshotAs(OutputType.BYTES);
        } catch (RuntimeException e) {
            LOG.warn("Screenshot capture failed: {}", e.getMessage());
            return new byte[0];
        }
    }

    public static Path captureFile(String scenarioName) {
        byte[] bytes = captureBytes();
        if (bytes.length == 0) {
            return null;
        }
        String safe = scenarioName.replaceAll("[^A-Za-z0-9._-]", "_");
        Path target = Paths.get(FrameworkConstants.SCREENSHOT_DIR,
                safe + "_" + LocalDateTime.now().format(STAMP) + ".png");
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            LOG.info("Screenshot saved: {}", target.toAbsolutePath());
            return target;
        } catch (IOException e) {
            LOG.warn("Could not write screenshot: {}", e.getMessage());
            return null;
        }
    }
}
