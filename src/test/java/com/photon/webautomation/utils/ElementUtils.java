package com.photon.webautomation.utils;

import com.photon.webautomation.constants.FrameworkConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

/**
 * SAFE INTERACTION PRIMITIVES.
 *
 * Page objects call these instead of touching WebElement directly. Each method
 * waits for the right condition first, logs the action, and handles
 * StaleElementReferenceException with a BOUNDED retry.
 *
 * Why bounded and not infinite: a stale element on a re-rendering SPA is normal
 * and worth one retry; a stale element that persists is a real defect and should
 * surface as a failure, not be spun on until the suite times out.
 */
public class ElementUtils {

    private static final Logger LOG = LogManager.getLogger(ElementUtils.class);

    private final WebDriver driver;
    private final WaitUtils waits;

    public ElementUtils(WebDriver driver) {
        this.driver = driver;
        this.waits = new WaitUtils(driver);
    }

    public void click(WebElement element) {
        retrying(() -> {
            waits.clickable(element).click();
            return null;
        }, "click");
    }

    public void type(WebElement element, String text) {
        retrying(() -> {
            WebElement e = waits.visible(element);
            e.clear();
            e.sendKeys(text);
            return null;
        }, "type");
    }

    public String text(WebElement element) {
        return retrying(() -> waits.visible(element).getText().trim(), "getText");
    }

    public String textOrEmpty(By locator) {
        try {
            return waits.visible(locator).getText().trim();
        } catch (TimeoutException | NoSuchElementException e) {
            return "";
        }
    }

    public boolean isDisplayed(By locator) {
        try {
            return waits.visible(locator).isDisplayed();
        } catch (TimeoutException | NoSuchElementException e) {
            return false;   // absence is an answer, not an error
        }
    }

    public void selectByVisibleText(WebElement element, String text) {
        new Select(waits.visible(element)).selectByVisibleText(text);
    }

    public void scrollIntoView(WebElement element) {
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block:'center'});", element);
    }

    public void hover(WebElement element) {
        new Actions(driver).moveToElement(waits.visible(element)).perform();
    }

    /**
     * Last resort for elements an overlay intercepts. Deliberately separate from
     * click() so that a JS click is a visible, reviewable decision in the diff -
     * a framework where every click silently falls back to JS will pass tests
     * against a UI a real user cannot operate.
     */
    public void jsClick(WebElement element) {
        LOG.warn("Falling back to JS click on {}", element);
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    public List<String> texts(By locator) {
        return waits.allVisible(locator).stream()
                .map(WebElement::getText)
                .map(String::trim)
                .toList();
    }

    private <T> T retrying(java.util.concurrent.Callable<T> action, String name) {
        StaleElementReferenceException last = null;
        for (int attempt = 0; attempt <= FrameworkConstants.STALE_ELEMENT_RETRIES; attempt++) {
            try {
                return action.call();
            } catch (StaleElementReferenceException e) {
                last = e;
                LOG.debug("Stale element on '{}', retry {}", name, attempt + 1);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
        throw last;
    }
}
