@FR-10
Feature: FR-10 Prevent overlapping reservations
  As the facility
  I want the system to guarantee that a pitch can never be reserved twice for the same time
  So that customers are never double-booked

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    And the administrator has confirmed that booking

  Scenario: The identical slot cannot be booked again
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_UNAVAILABLE"

  Scenario: A booking that partially overlaps is rejected
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "18:30" for 90 minutes
    Then the response status should be 409
    And the error code should be "SLOT_UNAVAILABLE"

  Scenario: A booking that starts exactly when the other ends is accepted
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "19:00" for 60 minutes
    Then the response status should be 201

  Scenario: The same time on a different pitch is accepted
    Given I am logged in as "customer Lina"
    When I book "Night Owl Dome" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201

  Scenario: A slot during maintenance cannot be booked
    Given I am logged in as "customer Lina"
    When I book "Eagle Park" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: Simultaneous requests for the same slot produce exactly one reservation
    When 8 different customers try to book "Royal Stadium" on "2026-11-10" at "20:00" for 60 minutes at the same time
    Then exactly 1 request should succeed and 7 should be rejected with status 409
    And there should be exactly 1 active booking at "Royal Stadium" on "2026-11-10"
