package com.photon.webautomation.pages;

import com.photon.webautomation.core.config.ConfigManager;
import com.photon.webautomation.core.config.FrameworkConfig;
import com.photon.webautomation.utils.ElementUtils;
import com.photon.webautomation.utils.WaitUtils;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.PageFactory;

/**
 * ABSTRACT parent of every page object.
 *
 * WHY ABSTRACT CLASS AND NOT AN INTERFACE (a standard interview question):
 * it carries shared STATE - the driver, the waits, the element helper. Interfaces
 * model a capability ("this thing can be searched"); abstract classes model an
 * is-a relationship WITH state ("a LoginPage is a page, and every page has a
 * driver"). If BasePage had no fields, an interface with default methods would be
 * the better choice.
 *
 * PageFactory.initElements is called here so no subclass has to remember it.
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WaitUtils waits;
    protected final ElementUtils elements;
    protected final FrameworkConfig config;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.waits = new WaitUtils(driver);
        this.elements = new ElementUtils(driver);
        this.config = ConfigManager.config();
        PageFactory.initElements(driver, this);
    }

    public String title() {
        return driver.getTitle();
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    protected void open(String path) {
        driver.get(config.baseUrl() + path);
        waits.pageLoaded();
    }

    /**
     * Every page declares how to recognise itself. Called after navigation so a
     * wrong-page failure reports "expected ProductsPage" rather than surfacing as
     * a confusing NoSuchElementException four steps later.
     */
    public abstract boolean isLoaded();
}
