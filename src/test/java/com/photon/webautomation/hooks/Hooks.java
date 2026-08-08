package com.photon.webautomation.hooks;

import com.photon.webautomation.constants.ContextKey;
import com.photon.webautomation.core.config.ConfigManager;
import com.photon.webautomation.core.context.TestContext;
import com.photon.webautomation.core.driver.DriverFactory;
import com.photon.webautomation.core.driver.DriverManager;
import com.photon.webautomation.utils.ScreenshotUtils;
import io.cucumber.java.After;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;

import java.util.UUID;

/**
 * THE FRAMEWORK'S LIFECYCLE. Hooks exist so that no scenario ever has to set
 * anything up or tear anything down itself.
 *
 * ORDERING RULES (a classic interview question - the two directions are OPPOSITE):
 *     @Before : LOWER order runs FIRST      0 -> 1
 *     @After  : HIGHER order runs FIRST     1 -> 0
 * That is what lets @After(order = 1) cleanup run while the driver is still alive,
 * and @After(order = 0) dispose the driver last. Get it backwards and every
 * cleanup fails against a dead session - silently, because cleanup is swallowed.
 *
 * NOTE: in this WEB-ONLY framework the driver hook is UNCONDITIONAL. In a hybrid
 * UI+API+DB framework it would be tagged @ui, so that an API-only scenario never
 * launches a browser. Here every scenario needs one, so a tag guard would be noise.
 */
public class Hooks {

    private static final Logger LOG = LogManager.getLogger(Hooks.class);

    private final TestContext ctx;

    /** Constructor injection - PicoContainer supplies the per-scenario TestContext. */
    public Hooks(TestContext ctx) {
        this.ctx = ctx;
    }

    @Before(order = 0)
    public void beforeScenario(Scenario scenario) {
        String correlationId = UUID.randomUUID().toString().substring(0, 8);
        ctx.set(ContextKey.CORRELATION_ID, correlationId);

        // MDC: stamps the correlation id and scenario name onto every log line on
        // this thread. In a 4-thread run an interleaved log without this is
        // unreadable, and an unreadable log is the same as no log.
        ThreadContext.put("correlationId", correlationId);
        ThreadContext.put("scenario", shortName(scenario));

        LOG.info(">>> START [{}] {}", correlationId, scenario.getName());

        // Force the config load HERE so broken configuration fails at scenario
        // start with a readable message, rather than 20 steps in.
        ConfigManager.config();
    }

    @Before(order = 1)
    public void startBrowser() {
        DriverManager.set(DriverFactory.create());
    }

    @AfterStep
    public void afterStep(Scenario scenario) {
        if (!DriverManager.isInitialised()) {
            return;
        }
        boolean capture = scenario.isFailed()
                ? ConfigManager.config().screenshotOnFail()
                : ConfigManager.config().screenshotOnStep();
        if (capture) {
            byte[] png = ScreenshotUtils.captureBytes();
            if (png.length > 0) {
                // Attaching to the SCENARIO puts the image on the FAILING STEP in
                // the report - the single highest-value diagnostic in the framework.
                scenario.attach(png, "image/png",
                        "step-" + (scenario.isFailed() ? "FAILED" : "ok"));
            }
        }
    }

    /**
     * Runs FIRST among the @After hooks, while the browser session is still alive.
     *
     * With no API layer, cleanup is a short UI journey. That is slower and less
     * reliable than a DELETE call, and it is an honest cost of the web-only scope.
     * The mitigation is to prefer READ-ONLY scenarios wherever the behaviour under
     * test allows it.
     */
    @After(order = 1)
    public void cleanUpTestData() {
        if (!DriverManager.isInitialised()) {
            return;
        }
        if (!ctx.scenario().contains(ContextKey.CART_ITEM_COUNT)) {
            return;
        }
        try {
            ctx.pages().cartPage().removeAllItems();   // leave the account as we found it
            LOG.info("UI cleanup: cart emptied");
        } catch (RuntimeException e) {
            // NEVER fail a passing scenario on cleanup.
            LOG.warn("UI cleanup failed - continuing: {}", e.getMessage());
        }
    }

    /** Runs LAST - dispose the browser and clear the ThreadLocal. */
    @After(order = 0)
    public void tearDown(Scenario scenario) {
        if (scenario.isFailed() && DriverManager.isInitialised()) {
            ScreenshotUtils.captureFile(scenario.getName());
            LOG.error("<<< FAILED  {} | url={}", scenario.getName(),
                    DriverManager.get().getCurrentUrl());
        } else {
            LOG.info("<<< {}  {}", scenario.getStatus(), scenario.getName());
        }
        DriverManager.unload();
        ThreadContext.clearAll();
    }

    private static String shortName(Scenario scenario) {
        String name = scenario.getName();
        return name.length() > 40 ? name.substring(0, 40) : name;
    }
}
