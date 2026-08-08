package com.photon.webautomation.stepdefinitions.ui;

import com.photon.webautomation.constants.ContextKey;
import com.photon.webautomation.core.context.TestContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A STEP DEFINITION DOES EXACTLY THREE THINGS:
 *   1. read the Gherkin parameters
 *   2. call a page object / API client / DB utility
 *   3. assert the outcome
 *
 * It contains no WebDriver, no By, no WebDriverWait, no Thread.sleep and no
 * business logic. If a step definition is longer than about ten lines, something
 * in it belongs in a page object.
 *
 * `driver.findElement(...)` inside a step definition is the most common
 * code-review rejection in a BDD framework, because it defeats the entire point
 * of the layer: a UI change would then touch thirty files instead of one.
 */
public class LoginSteps {

    private final TestContext ctx;

    public LoginSteps(TestContext ctx) {   // constructor injection, never a static
        this.ctx = ctx;
    }

    @Given("the shopper is on the login page")
    public void onLoginPage() {
        ctx.pages().loginPage().open();
    }

    @When("the shopper logs in as {string} with password {string}")
    public void logsIn(String username, String password) {
        ctx.pages().loginPage().loginAs(username, password);
        ctx.set(ContextKey.LOGGED_IN_USER, username);
    }

    /**
     * Credentials come from configuration, never from the feature file. In a real
     * project the password resolves from the TEST_USER_PASSWORD environment
     * variable injected by the CI credential store - so the Gherkin stays readable
     * AND no secret is ever committed.
     */
    @When("the shopper logs in as the standard test user")
    public void logsInAsStandardUser() {
        String user = ctx.config().testUser();
        ctx.pages().loginPage().loginAs(user, ctx.config().testUserPassword());
        ctx.set(ContextKey.LOGGED_IN_USER, user);
    }

    @When("the shopper attempts to log in as {string} with password {string}")
    public void attemptsLogin(String username, String password) {
        ctx.pages().loginPage().loginExpectingFailure(username, password);
    }

    @Then("the product catalogue is displayed")
    public void catalogueDisplayed() {
        assertThat(ctx.pages().productsPage().isLoaded())
                .as("Products page loaded for user '%s'",
                        ctx.get(ContextKey.LOGGED_IN_USER, String.class))
                .isTrue();
    }

    @Then("the login error message is {string}")
    public void loginErrorIs(String expected) {
        assertThat(ctx.pages().loginPage().errorMessage())
                .as("Login error banner")          // .as(...) makes the FAILURE message
                .isEqualTo(expected);              // say what was checked, not just X != Y
    }
}
