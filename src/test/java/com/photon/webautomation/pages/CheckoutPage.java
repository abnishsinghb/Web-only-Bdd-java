package com.photon.webautomation.pages;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

public class CheckoutPage extends BasePage {

    @FindBy(id = "first-name")
    private WebElement firstNameInput;

    @FindBy(id = "last-name")
    private WebElement lastNameInput;

    @FindBy(id = "postal-code")
    private WebElement postcodeInput;

    @FindBy(id = "continue")
    private WebElement continueButton;

    @FindBy(id = "finish")
    private WebElement finishButton;

    public CheckoutPage(WebDriver driver) {
        super(driver);
    }

    @Override
    public boolean isLoaded() {
        return elements.isDisplayed(By.id("first-name"));
    }

    @Step("Enter delivery details for {firstName} {lastName}")
    public CheckoutPage enterDeliveryDetails(String firstName, String lastName, String postcode) {
        elements.type(firstNameInput, firstName);
        elements.type(lastNameInput, lastName);
        elements.type(postcodeInput, postcode);
        elements.click(continueButton);
        return this;
    }

    /** Reports state. The step definition owns the assertion. */
    public double orderTotal() {
        String label = elements.textOrEmpty(By.cssSelector(".summary_total_label"));
        return label.isEmpty() ? 0d : Double.parseDouble(label.replaceAll("[^0-9.]", ""));
    }

    public double itemSubtotal() {
        String label = elements.textOrEmpty(By.cssSelector(".summary_subtotal_label"));
        return label.isEmpty() ? 0d : Double.parseDouble(label.replaceAll("[^0-9.]", ""));
    }

    @Step("Confirm the order")
    public CheckoutPage finish() {
        elements.click(finishButton);
        return this;
    }

    public String confirmationMessage() {
        return elements.textOrEmpty(By.cssSelector(".complete-header"));
    }

    public String validationError() {
        return elements.textOrEmpty(By.cssSelector("[data-test='error']"));
    }
}
