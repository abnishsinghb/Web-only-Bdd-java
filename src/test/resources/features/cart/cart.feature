@cart
Feature: Shopping cart
  As a shopper
  I want items I select to be held in my cart
  So that I can review them before paying

  Background:
    Given the shopper is on the login page
    And the shopper logs in as the standard test user

  @smoke @regression @JIRA-1010
  Scenario: Items added from the catalogue appear in the cart
    # A DATA TABLE, not a Scenario Outline: adding three items is ONE logical
    # action with several inputs, and the rows are not independent test cases.
    When the shopper adds the following items to the cart:
      | Sauce Labs Backpack   |
      | Sauce Labs Bike Light |
      | Sauce Labs Onesie     |
    Then the cart badge shows 3
    When the shopper opens the cart
    Then the cart contains 3 items
    And the cart contains "Sauce Labs Backpack"

  @regression @JIRA-1011
  Scenario: Catalogue can be sorted by price
    When the shopper sorts the catalogue by "Price (low to high)"
    Then the products are ordered by price from low to high
