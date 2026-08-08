package com.photon.webautomation.stepdefinitions.common;

import com.photon.webautomation.core.context.TestContext;
import com.photon.webautomation.core.driver.DriverManager;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps shared across areas. KEEP THIS SMALL.
 *
 * A bloated CommonSteps is a reliable sign that steps are being written for the
 * author's convenience rather than to express behaviour - and because Cucumber
 * matches steps GLOBALLY by text, it is also where duplicate-step collisions start.
 */
public class CommonSteps {

    private final TestContext ctx;

    public CommonSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    @When("the user navigates to {string}")
    public void navigateTo(String path) {
        DriverManager.get().get(ctx.config().baseUrl() + path);
    }

    @Then("the page title contains {string}")
    public void pageTitleContains(String expected) {
        assertThat(DriverManager.get().getTitle())
                .as("Browser page title")
                .contains(expected);
    }

    @Then("the current url contains {string}")
    public void urlContains(String fragment) {
        assertThat(DriverManager.get().getCurrentUrl())
                .as("Current URL")
                .contains(fragment);
    }
}
