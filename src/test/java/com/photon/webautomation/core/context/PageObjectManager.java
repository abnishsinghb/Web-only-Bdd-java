package com.photon.webautomation.core.context;

import com.photon.webautomation.core.driver.DriverManager;
import com.photon.webautomation.pages.CartPage;
import com.photon.webautomation.pages.CheckoutPage;
import com.photon.webautomation.pages.LoginPage;
import com.photon.webautomation.pages.ProductsPage;
import org.openqa.selenium.WebDriver;

/**
 * LAZY CACHE OF PAGE OBJECTS, ONE SET PER SCENARIO.
 *
 * Two reasons this class exists rather than `new LoginPage(driver)` in every step:
 *  1. PageFactory.initElements() is not free. Creating the same page object in six
 *     consecutive steps re-proxies every @FindBy field six times.
 *  2. It gives step definitions a single, discoverable entry point:
 *     ctx.pages().loginPage().loginAs(...)
 *
 * Lazy, NOT eager. The driver does not exist when PicoContainer builds TestContext
 * (that happens before the @Before hook runs), so pages must be created on first use.
 * Building them in the constructor is the single most common way to break this design.
 */
public class PageObjectManager {

    private LoginPage loginPage;
    private ProductsPage productsPage;
    private CartPage cartPage;
    private CheckoutPage checkoutPage;

    private WebDriver driver() {
        return DriverManager.get();
    }

    public LoginPage loginPage() {
        return loginPage == null ? (loginPage = new LoginPage(driver())) : loginPage;
    }

    public ProductsPage productsPage() {
        return productsPage == null ? (productsPage = new ProductsPage(driver())) : productsPage;
    }

    public CartPage cartPage() {
        return cartPage == null ? (cartPage = new CartPage(driver())) : cartPage;
    }

    public CheckoutPage checkoutPage() {
        return checkoutPage == null ? (checkoutPage = new CheckoutPage(driver())) : checkoutPage;
    }
}
