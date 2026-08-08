@checkout
Feature: Checkout
  As a shopper
  I want to confirm my order and see it acknowledged
  So that I know the purchase has been accepted

  Background:
    Given the shopper is on the login page
    And the shopper logs in as the standard test user

  @smoke @regression @critical @JIRA-1020
  Scenario: A shopper completes an order end to end
    When the shopper adds "Sauce Labs Backpack" to the cart
    And the shopper opens the cart
    And the shopper proceeds to checkout
    And the shopper enters delivery details "Priya", "Sharma", "SW1A 1AA"
    Then the order total is greater than the item subtotal
    When the shopper confirms the order
    Then the order confirmation message is "Thank you for your order!"

  @regression @negative @JIRA-1021
  Scenario: Delivery details are mandatory
    When the shopper adds "Sauce Labs Backpack" to the cart
    And the shopper opens the cart
    And the shopper proceeds to checkout
    And the shopper enters delivery details "", "", ""
    Then the checkout validation error is "Error: First Name is required"
