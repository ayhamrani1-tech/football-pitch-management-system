@FR-02
Feature: FR-02 Login and logout
  As a registered user
  I want to sign in securely and sign out again
  So that only I can use my account

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Customer logs in with correct credentials
    When I log in with email "ahmad@example.com" and password "Customer@123"
    Then the response status should be 200
    And the response field "user.role" should be "CUSTOMER"
    And the response field "token" should not be empty

  Scenario: Login with a wrong password is rejected with a generic message
    When I log in with email "ahmad@example.com" and password "Wrong123"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Login with blank credentials is rejected
    When I log in with email "" and password ""
    Then the response status should be 400
    And the error code should be "CREDENTIALS_REQUIRED"

  Scenario: The account is locked after five failed attempts
    When I log in with email "ahmad@example.com" and a wrong password 5 times
    And I log in with email "ahmad@example.com" and password "Customer@123"
    Then the response status should be 423
    And the error code should be "ACCOUNT_LOCKED"

  Scenario: A token can no longer be used after logout
    Given I am logged in as "customer Ahmad"
    When I log out
    Then the response status should be 204
    When I send a GET request to "/api/auth/me"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"
