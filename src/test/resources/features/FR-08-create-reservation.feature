@FR-08
Feature: FR-08 Create a reservation
  As a customer
  I want to reserve a pitch for a date, start time and duration
  So that the pitch is held for my game

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer reserves a free slot
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201
    And the response field "status" should be "PENDING"
    And the response field "reference" should start with "FP-261110-"
    And the response field "payment.status" should be "UNPAID"
    And the response field "payment.method" should be "CASH_AT_FACILITY"

  Scenario: Booking is confirmed immediately when auto-confirm is enabled
    Given I am logged in as "the administrator"
    And I send a PUT request to "/api/admin/settings" with:
      """
      {"values": {"booking.auto-confirm": "true"}}
      """
    And I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201
    And the response field "status" should be "CONFIRMED"

  Scenario: A visitor who is not logged in cannot reserve
    Given I am a guest visitor
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Staff accounts cannot create customer reservations
    Given I am logged in as "the administrator"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: An inactive pitch cannot be reserved
    Given I am logged in as "customer Ahmad"
    When I book "Training Ground B" on "2026-11-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "PITCH_INACTIVE"

  Scenario: A duration that is not a multiple of 30 minutes is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "10:00" for 75 minutes
    Then the response status should be 400
    And the error code should be "INVALID_DURATION"

  Scenario: A reservation outside the pitch opening hours is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Eagle Park" on "2026-11-10" at "08:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "OUTSIDE_OPERATING_HOURS"

  Scenario: A reservation beyond the 30-day booking horizon is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-12-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "BEYOND_HORIZON"
