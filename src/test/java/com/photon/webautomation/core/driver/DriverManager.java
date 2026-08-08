package com.photon.webautomation.core.driver;

import com.photon.webautomation.core.exceptions.FrameworkException;
import org.openqa.selenium.WebDriver;

/**
 * THE SINGLE MOST IMPORTANT CLASS FOR PARALLEL EXECUTION.
 *
 * One WebDriver per thread, held in a ThreadLocal. Nothing else in the framework
 * ever holds a driver reference in a field that outlives a scenario.
 *
 * The anti-pattern this exists to prevent:
 *      public static WebDriver driver;      // every thread fights over one browser
 *
 * Note unload() calls remove() as well as quit(). quit() alone closes the browser
 * but leaves the ThreadLocal entry attached to the (pooled, long-lived) TestNG
 * worker thread -> on a Jenkins agent that is a driver reference leaked per
 * scenario, and eventually an OOM on a long regression run.
 */
public final class DriverManager {

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
        // utility class - no instances
    }

    public static void set(WebDriver driver) {
        DRIVER.set(driver);
    }

    public static WebDriver get() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new FrameworkException(
                    "WebDriver not initialised for thread '" + Thread.currentThread().getName()
                            + "'. Is the scenario tagged @ui? The driver is created by a tagged @Before hook.");
        }
        return driver;
    }

    public static boolean isInitialised() {
        return DRIVER.get() != null;
    }

    public static void unload() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                DRIVER.remove();   // <-- prevents the CI memory leak
            }
        }
    }
}
