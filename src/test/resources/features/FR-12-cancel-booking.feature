@FR-12
Feature: FR-12 Cancel a booking
  As a customer
  I want to cancel my reservation up to 24 hours before it starts
  So that the slot is released for other players

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer cancels a pending booking before the deadline
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 200
    And the response field "status" should be "CANCELLED"

  Scenario: Customer cancels a confirmed booking before the deadline
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And the administrator has confirmed that booking
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 200
    And the response field "status" should be "CANCELLED"

  Scenario: Cancellation is refused less than 24 hours before the start
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-09" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 422
    And the error code should be "CANCELLATION_DEADLINE_PASSED"

  Scenario: A booking cannot be cancelled twice
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    And I cancel that booking
    When I cancel that booking
    Then the response status should be 409
    And the error code should be "INVALID_STATUS_TRANSITION"

  Scenario: A customer cannot cancel someone else's booking
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Lina"
    When I cancel that booking
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: The cancelled slot becomes available again
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    And I cancel that booking
    And I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    Then the response status should be 201
