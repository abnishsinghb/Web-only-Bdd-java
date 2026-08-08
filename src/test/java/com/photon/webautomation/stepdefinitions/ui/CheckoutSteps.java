package com.photon.webautomation.stepdefinitions.ui;

import com.photon.webautomation.constants.ContextKey;
import com.photon.webautomation.core.context.TestContext;
import com.photon.webautomation.pages.CheckoutPage;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

public class CheckoutSteps {

    private final TestContext ctx;

    public CheckoutSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    @When("the shopper opens the cart")
    public void opensCart() {
        ctx.pages().productsPage().openCart();
    }

    @When("the shopper proceeds to checkout")
    public void proceedsToCheckout() {
        ctx.pages().cartPage().checkout();
    }

    @When("the shopper enters delivery details {string}, {string}, {string}")
    public void entersDeliveryDetails(String first, String last, String postcode) {
        ctx.pages().checkoutPage().enterDeliveryDetails(first, last, postcode);
    }

    @When("the shopper confirms the order")
    public void confirmsOrder() {
        CheckoutPage checkout = ctx.pages().checkoutPage();
        ctx.set(ContextKey.ORDER_TOTAL, checkout.orderTotal());
        checkout.finish();
    }

    @Then("the cart contains {int} item(s)")
    public void cartContains(int expected) {
        assertThat(ctx.pages().cartPage().itemCount())
                .as("Items in cart")
                .isEqualTo(expected);
    }

    @Then("the cart contains {string}")
    public void cartContainsProduct(String product) {
        assertThat(ctx.pages().cartPage().itemNames())
                .as("Products in cart")
                .contains(product);
    }

    @Then("the order confirmation message is {string}")
    public void confirmationIs(String expected) {
        assertThat(ctx.pages().checkoutPage().confirmationMessage())
                .as("Order confirmation banner")
                .isEqualToIgnoringCase(expected);
    }

    @Then("the order total is greater than the item subtotal")
    public void totalIncludesTax() {
        CheckoutPage checkout = ctx.pages().checkoutPage();
        assertThat(checkout.orderTotal())
                .as("Order total should include tax on top of the subtotal")
                .isGreaterThan(checkout.itemSubtotal());
    }

    @Then("the checkout validation error is {string}")
    public void validationErrorIs(String expected) {
        assertThat(ctx.pages().checkoutPage().validationError())
                .as("Checkout validation message")
                .isEqualTo(expected);
    }
}
