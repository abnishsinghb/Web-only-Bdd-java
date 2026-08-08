package com.photon.webautomation.stepdefinitions.ui;

import com.photon.webautomation.constants.ContextKey;
import com.photon.webautomation.core.context.TestContext;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ProductSteps {

    private final TestContext ctx;

    public ProductSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    /**
     * A DATA TABLE (not a Scenario Outline) because adding three items to a cart is
     * ONE logical action with several inputs. Use Scenario Outline when each row
     * must PASS OR FAIL INDEPENDENTLY - that distinction is worth stating explicitly
     * in an interview.
     */
    @When("the shopper adds the following items to the cart:")
    public void addsItems(List<String> products) {
        products.forEach(p -> ctx.pages().productsPage().addToCart(p));
        ctx.set(ContextKey.CART_ITEM_COUNT, products.size());
        ctx.set(ContextKey.LAST_PRODUCT_NAME, products.get(products.size() - 1));
    }

    @When("the shopper adds {string} to the cart")
    public void addsItem(String product) {
        ctx.pages().productsPage().addToCart(product);
        ctx.set(ContextKey.LAST_PRODUCT_NAME, product);
        // also record the count: the @After cleanup hook keys off CART_ITEM_COUNT,
        // so without this a checkout scenario that fails mid-flow leaves its items
        // in the cart and pollutes the next run against the same account
        ctx.set(ContextKey.CART_ITEM_COUNT, 1);
    }

    @When("the shopper sorts the catalogue by {string}")
    public void sortsBy(String option) {
        ctx.pages().productsPage().sortBy(option);
    }

    @Then("the cart badge shows {int}")
    public void cartBadgeShows(int expected) {
        assertThat(ctx.pages().productsPage().header().cartItemCount())
                .as("Cart badge count")
                .isEqualTo(expected);
    }

    @Then("the catalogue shows {int} products")
    public void catalogueShows(int expected) {
        assertThat(ctx.pages().productsPage().productCount())
                .as("Number of products in the catalogue")
                .isEqualTo(expected);
    }

    @Then("the products are ordered by price from low to high")
    public void productsOrderedByPrice() {
        assertThat(ctx.pages().productsPage().productPrices())
                .as("Product prices in display order")
                .isSorted();
    }
}
