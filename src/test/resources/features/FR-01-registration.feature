@FR-01
Feature: FR-01 User registration
  As a visitor
  I want to create a customer account
  So that I can reserve football pitches online

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor registers with valid details
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    Then the response status should be 201
    And the response field "user.role" should be "CUSTOMER"
    And the response field "user.email" should be "sami@example.com"
    And the response field "token" should not be empty

  Scenario: Registration is refused when the email is already registered
    When I register with the following details:
      | fullName | Ahmad Two         |
      | email    | ahmad@example.com |
      | phone    | 0791234567        |
      | password | Passw0rd          |
    Then the response status should be 409
    And the error code should be "EMAIL_IN_USE"

  Scenario: Registration is refused for a malformed email address
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami.example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "email"

  Scenario: Registration is refused when the password has no digit
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Password         |
    Then the response status should be 400
    And the field errors should include "password"

  Scenario: Registration is refused when the confirmation does not match
    When I register with the following details:
      | fullName        | Sami Odeh        |
      | email           | sami@example.com |
      | phone           | 0791234567       |
      | password        | Passw0rd         |
      | confirmPassword | Passw0rd!        |
    Then the response status should be 400
    And the field errors should include "confirmPassword"

  Scenario: The new customer can log in immediately after registering
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    And I log in with email "sami@example.com" and password "Passw0rd"
    Then the response status should be 200
    And the response field "user.fullName" should be "Sami Odeh"
