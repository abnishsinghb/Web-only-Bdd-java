package com.photon.webautomation.pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import java.util.List;

public class CartPage extends BasePage {

    @FindBy(id = "checkout")
    private WebElement checkoutButton;

    @FindBy(id = "continue-shopping")
    private WebElement continueShoppingButton;

    private static final By CART_ITEM_NAMES = By.cssSelector(".cart_item .inventory_item_name");
    private static final By REMOVE_BUTTONS  = By.cssSelector(".cart_item button[id^='remove']");

    public CartPage(WebDriver driver) {
        super(driver);
    }

    @Override
    public boolean isLoaded() {
        return elements.isDisplayed(By.cssSelector(".cart_list"));
    }

    public List<String> itemNames() {
        return driver.findElements(CART_ITEM_NAMES).stream()
                .map(WebElement::getText)
                .map(String::trim)
                .toList();
    }

    public int itemCount() {
        return driver.findElements(By.cssSelector(".cart_item")).size();
    }

    /**
     * UI-only cleanup. In a framework with an API layer this would be a single
     * DELETE call in an @After hook; without one, undoing what a scenario created
     * means walking the UI. Slower and less reliable - an honest cost of the
     * web-only scope, and the reason read-only scenarios are preferred.
     */
    @Step("Remove every item from the cart")
    public CartPage removeAllItems() {
        List<WebElement> removeButtons = driver.findElements(REMOVE_BUTTONS);
        // iterate by re-querying: the list goes stale as soon as one row is removed
        while (!removeButtons.isEmpty()) {
            elements.click(removeButtons.get(0));
            removeButtons = driver.findElements(REMOVE_BUTTONS);
        }
        return this;
    }

    @Step("Proceed to checkout")
    public CheckoutPage checkout() {
        elements.click(checkoutButton);
        return new CheckoutPage(driver);
    }

    public ProductsPage continueShopping() {
        elements.click(continueShoppingButton);
        return new ProductsPage(driver);
    }
}
