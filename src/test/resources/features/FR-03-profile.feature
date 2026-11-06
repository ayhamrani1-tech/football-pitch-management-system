@FR-03
Feature: FR-03 Manage customer profile
  As a customer
  I want to view and update my personal details and password
  So that the facility can contact me and my account stays secure

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer views the profile with booking statistics
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/profile"
    Then the response status should be 200
    And the response field "user.email" should be "ahmad@example.com"
    And the response field "totalBookings" should be "0"

  Scenario: Profile cannot be viewed without logging in
    Given I am a guest visitor
    When I send a GET request to "/api/profile"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Customer updates the profile with valid details
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile" with:
      """
      {"fullName": "Ahmad Nasser", "phone": "0791110001", "city": "Irbid",
       "dateOfBirth": "1995-05-10", "preferredPosition": "Goalkeeper"}
      """
    Then the response status should be 200
    And the response field "city" should be "Irbid"
    And the response field "preferredPosition" should be "Goalkeeper"

  Scenario: A date of birth in the future is rejected
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile" with:
      """
      {"fullName": "Ahmad Nasser", "phone": "0791110001", "city": "Amman", "dateOfBirth": "2027-01-01"}
      """
    Then the response status should be 400
    And the field errors should include "dateOfBirth"

  Scenario: Customer changes the password and logs in with the new one
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile/password" with:
      """
      {"currentPassword": "Customer@123", "newPassword": "NewPass123", "confirmPassword": "NewPass123"}
      """
    Then the response status should be 200
    When I log in with email "ahmad@example.com" and password "NewPass123"
    Then the response status should be 200

  Scenario: Password change is refused when the current password is wrong
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile/password" with:
      """
      {"currentPassword": "Wrong123", "newPassword": "NewPass123", "confirmPassword": "NewPass123"}
      """
    Then the response status should be 400
    And the field errors should include "currentPassword"
