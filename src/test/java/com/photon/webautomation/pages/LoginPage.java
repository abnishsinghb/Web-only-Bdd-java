package com.photon.webautomation.pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

/**
 * PAGE OBJECT MODEL.
 *
 * Rules this class demonstrates, all of which are code-review gates:
 *   - locators are PRIVATE. If a step needs an element, the page needs a method.
 *   - methods are named as BUSINESS ACTIONS (loginAs), not mechanics (clickButton).
 *   - a successful action RETURNS THE NEXT PAGE OBJECT, so illegal flows fail at
 *     compile time and steps read as a chain.
 *   - NO ASSERTIONS. This page reports state (errorMessage()); the step definition
 *     decides whether that state is correct. Mixing the two kills reuse across
 *     scenarios with different expectations.
 *   - NO TEST DATA. The page never knows a username; it receives one.
 */
public class LoginPage extends BasePage {

    @FindBy(id = "user-name")
    private WebElement usernameInput;

    @FindBy(id = "password")
    private WebElement passwordInput;

    @FindBy(id = "login-button")
    private WebElement loginButton;

    @FindBy(css = "[data-test='error']")
    private WebElement errorBanner;

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    @Step("Open the login page")
    public LoginPage open() {
        open("/");
        return this;
    }

    @Override
    public boolean isLoaded() {
        return elements.isDisplayed(By.id("login-button"));
    }

    @Step("Log in as {username}")
    public ProductsPage loginAs(String username, String password) {
        elements.type(usernameInput, username);
        elements.type(passwordInput, password);
        elements.click(loginButton);
        return new ProductsPage(driver);          // fluent chaining
    }

    /** For the negative path: we stay on the login page, so we return this. */
    @Step("Attempt login as {username}")
    public LoginPage loginExpectingFailure(String username, String password) {
        elements.type(usernameInput, username);
        elements.type(passwordInput, password);
        elements.click(loginButton);
        return this;
    }

    public String errorMessage() {
        return elements.textOrEmpty(By.cssSelector("[data-test='error']"));
    }
}
