@FR-17
Feature: FR-17 Working hours and schedules
  As a staff member with schedule permissions
  I want to manage the facility opening hours and see the booking calendar
  So that customers can only book while the facility is open

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: The administrator views the weekly working hours
    When I send a GET request to "/api/admin/working-hours"
    Then the response status should be 200
    And the response should contain 7 items

  Scenario: New opening hours apply to new bookings
    Given I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "TUESDAY", "open": true, "openTime": "12:00", "closeTime": "20:00"}]
      """
    And the response status should be 200
    And I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "OUTSIDE_OPERATING_HOURS"

  Scenario: Closing time before opening time is rejected
    When I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "MONDAY", "open": true, "openTime": "20:00", "closeTime": "08:00"}]
      """
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"

  Scenario: The weekly calendar shows bookings and maintenance periods
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    When I send a GET request to "/api/admin/schedule?from=2026-11-09&to=2026-11-15"
    Then the response status should be 200
    And the response should contain 2 items
    And an item should have "kind" equal to "BOOKING"
    And an item should have "kind" equal to "BLOCK"

  Scenario: A calendar range longer than 62 days is rejected
    When I send a GET request to "/api/admin/schedule?from=2026-11-01&to=2027-01-03"
    Then the response status should be 400
    And the field errors should include "to"

  Scenario: An employee without the manage-schedule permission cannot change the hours
    Given I am logged in as "receptionist Dana"
    When I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "MONDAY", "open": true, "openTime": "08:00", "closeTime": "22:00"}]
      """
    Then the response status should be 403
    And the error code should be "FORBIDDEN"
