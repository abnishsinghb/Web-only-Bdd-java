package com.photon.webautomation.pages;

import com.photon.webautomation.pages.components.HeaderComponent;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import java.util.List;

public class ProductsPage extends BasePage {

    private final HeaderComponent header;

    @FindBy(css = ".title")
    private WebElement pageTitle;

    @FindBy(css = "[data-test='product-sort-container']")
    private WebElement sortDropdown;

    private static final By PRODUCT_NAMES  = By.cssSelector(".inventory_item_name");
    private static final By PRODUCT_PRICES = By.cssSelector(".inventory_item_price");

    public ProductsPage(WebDriver driver) {
        super(driver);
        this.header = new HeaderComponent(driver);
    }

    public HeaderComponent header() {
        return header;
    }

    @Override
    public boolean isLoaded() {
        return elements.isDisplayed(By.cssSelector(".inventory_list"));
    }

    public String heading() {
        return elements.text(pageTitle);
    }

    @Step("Add '{productName}' to the cart")
    public ProductsPage addToCart(String productName) {
        driver.findElement(addButtonFor(productName)).click();
        return this;
    }

    @Step("Sort products by {option}")
    public ProductsPage sortBy(String option) {
        elements.selectByVisibleText(sortDropdown, option);
        return this;
    }

    public List<String> productNames() {
        return elements.texts(PRODUCT_NAMES);
    }

    public List<Double> productPrices() {
        return elements.texts(PRODUCT_PRICES).stream()
                .map(p -> Double.parseDouble(p.replace("$", "")))
                .toList();
    }

    public int productCount() {
        return driver.findElements(PRODUCT_NAMES).size();
    }

    public CartPage openCart() {
        header.openCart();
        return new CartPage(driver);
    }

    /**
     * Locator built from the business identifier rather than a positional index.
     * "the third add button" breaks the moment the catalogue changes; "the add
     * button for Sauce Labs Backpack" does not.
     */
    private By addButtonFor(String productName) {
        String id = "add-to-cart-" + productName.toLowerCase().replace(" ", "-");
        return By.cssSelector("[data-test='" + id + "']");
    }
}
