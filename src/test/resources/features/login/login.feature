# DECLARATIVE, not imperative. Nothing here mentions an id, an XPath or a URL.
# A business analyst can read this file and disagree with it - which is the entire
# point of BDD. If they cannot, the file is wrong and you are paying Gherkin's
# indirection cost for none of its benefit.
@login
Feature: Shopper authentication
  As a returning shopper
  I want to sign in to the store
  So that I can place an order against my account

  Background:
    Given the shopper is on the login page

  @smoke @regression @critical @JIRA-1001
  Scenario: A valid shopper reaches the catalogue
    When the shopper logs in as "standard_user" with password "secret_sauce"
    Then the product catalogue is displayed
    And the catalogue shows 6 products

  # Scenario Outline - NOT a data table - because each row must FAIL INDEPENDENTLY.
  # A locked-out account and a bad password are two separate defects.
  @regression @negative @JIRA-1002
  Scenario Outline: Invalid credentials are rejected
    When the shopper attempts to log in as "<username>" with password "<password>"
    Then the login error message is "<message>"

    Examples:
      | username        | password       | message                                                                   |
      | standard_user   | wrong_password | Epic sadface: Username and password do not match any user in this service |
      | unknown_user    | secret_sauce   | Epic sadface: Username and password do not match any user in this service |
      | locked_out_user | secret_sauce   | Epic sadface: Sorry, this user has been locked out.                       |
