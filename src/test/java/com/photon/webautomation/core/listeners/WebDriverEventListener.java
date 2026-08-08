package com.photon.webautomation.core.listeners;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.events.WebDriverListener;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * DECORATOR PATTERN (Selenium 4's EventFiringDecorator).
 *
 * Wraps the driver so that EVERY click, input and navigation is logged without a
 * single log statement inside a test or page object.
 *
 * Value in practice: when a scenario fails on CI at 2am, the log alone tells you
 * the exact sequence of interactions and the last element touched - you rarely
 * need to reproduce locally.
 */
public class WebDriverEventListener implements WebDriverListener {

    private static final Logger LOG = LogManager.getLogger(WebDriverEventListener.class);

    @Override
    public void beforeGet(WebDriver driver, String url) {
        LOG.info("NAVIGATE -> {}", url);
    }

    @Override
    public void beforeClick(WebElement element) {
        LOG.info("CLICK    -> {}", describe(element));
    }

    @Override
    public void beforeSendKeys(WebElement element, CharSequence... keys) {
        LOG.info("TYPE     -> {} = '{}'", describe(element), mask(element, String.join("", keys)));
    }

    @Override
    public void beforeFindElement(WebDriver driver, By locator) {
        LOG.debug("FIND     -> {}", locator);
    }

    @Override
    public void onError(Object target, Method method, Object[] args, InvocationTargetException e) {
        LOG.error("WEBDRIVER ERROR in {}: {}", method.getName(), e.getMessage());
    }

    private static String describe(WebElement element) {
        try {
            String text = element.getText();
            return (text == null || text.isBlank())
                    ? element.toString()
                    : "'" + text.replace('\n', ' ').trim() + "'";
        } catch (RuntimeException e) {
            return "<stale element>";
        }
    }

    /**
     * Never log a password, even at DEBUG. A framework that leaks credentials into
     * a CI log is a security incident in a bank, not a code review comment.
     */
    private static String mask(WebElement element, String value) {
        try {
            if ("password".equalsIgnoreCase(element.getDomAttribute("type"))) {
                return "******";
            }
        } catch (RuntimeException ignored) {
            // element went stale between the action and the log - not worth failing over
        }
        return value;
    }
}
