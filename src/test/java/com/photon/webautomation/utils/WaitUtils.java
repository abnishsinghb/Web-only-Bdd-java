package com.photon.webautomation.utils;

import com.photon.webautomation.core.config.ConfigManager;
import com.photon.webautomation.core.config.FrameworkConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

/**
 * EVERY WAIT IN THE FRAMEWORK GOES THROUGH HERE.
 *
 * Three things this centralisation buys:
 *   1. timeouts become configurable per environment (UAT is slower than QA)
 *   2. every wait is logged uniformly
 *   3. it makes doing the right thing EASIER than adding a Thread.sleep -
 *      which is the only durable way to keep sleeps out of a codebase
 *
 * Implicit waits are never set anywhere. Mixing implicit + explicit waits gives
 * unpredictable compound timeouts (a documented Selenium trap) - so we use
 * explicit only, always.
 */
public class WaitUtils {

    // NOTE: this helper is called explicitWait(), NOT wait().
    // A no-arg wait() would clash with java.lang.Object.wait(), which is FINAL,
    // so it does not compile. Same trap applies to notify() and notifyAll().

    private final WebDriver driver;
    private final FrameworkConfig cfg = ConfigManager.config();

    public WaitUtils(WebDriver driver) {
        this.driver = driver;
    }

    private WebDriverWait explicitWait() {
        return new WebDriverWait(driver, Duration.ofSeconds(cfg.explicitTimeout()));
    }

    private WebDriverWait explicitWait(int seconds) {
        return new WebDriverWait(driver, Duration.ofSeconds(seconds));
    }

    public WebElement visible(WebElement element) {
        return explicitWait().until(ExpectedConditions.visibilityOf(element));
    }

    public WebElement visible(By locator) {
        return explicitWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement clickable(WebElement element) {
        return explicitWait().until(ExpectedConditions.elementToBeClickable(element));
    }

    public List<WebElement> allVisible(By locator) {
        return explicitWait().until(ExpectedConditions.visibilityOfAllElementsLocatedBy(locator));
    }

    public boolean invisible(By locator) {
        return explicitWait().until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    public boolean textToBe(By locator, String text) {
        return explicitWait().until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
    }

    public boolean urlContains(String fragment) {
        return explicitWait().until(ExpectedConditions.urlContains(fragment));
    }

    /** Waits for the document to finish loading - useful after a full page navigation. */
    public void pageLoaded() {
        explicitWait(cfg.pageLoadTimeout()).until((ExpectedCondition<Boolean>) d ->
                "complete".equals(((org.openqa.selenium.JavascriptExecutor) d)
                        .executeScript("return document.readyState")));
    }

    /**
     * FluentWait for the awkward cases: an async grid refresh, a websocket push,
     * a value that settles after a poll. Ignores stale elements while polling,
     * which is exactly the class of flakiness a plain WebDriverWait leaves behind.
     */
    public <T> T until(Function<WebDriver, T> condition, String description) {
        return new FluentWait<>(driver)
                .withTimeout(Duration.ofSeconds(cfg.explicitTimeout()))
                .pollingEvery(Duration.ofMillis(cfg.pollingMillis()))
                .ignoring(NoSuchElementException.class, StaleElementReferenceException.class)
                .withMessage(description)
                .until(condition);
    }
}
