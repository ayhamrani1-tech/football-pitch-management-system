@FR-18
Feature: FR-18 Maintenance and blocked time
  As a staff member with schedule permissions
  I want to block a pitch or the whole facility for maintenance, events or holidays
  So that no reservations are accepted while a pitch cannot be used

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: Staff block a free period for maintenance
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": false}
      """
    Then the response status should be 201
    And the response field "cancelledBookings" should contain 0 items
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: A block that overlaps an active booking is refused by default
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": false}
      """
    Then the response status should be 409
    And the error code should be "BLOCK_CONFLICTS_WITH_BOOKINGS"

  Scenario: Overlapping bookings are cancelled and the customer is notified on request
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": true}
      """
    Then the response status should be 201
    And the response field "cancelledBookings.0" should be "{booking}"
    And "customer Ahmad" should have a notification of type "BOOKING_CANCELLED"

  Scenario: A facility-wide holiday blocks every pitch
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"type": "HOLIDAY", "start": "2026-11-18T00:00", "end": "2026-11-19T00:00", "reason": "National holiday"}
      """
    Then the response status should be 201
    Given I am logged in as "customer Ahmad"
    When I book "Royal Stadium" on "2026-11-18" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: A block that ends before it starts is rejected
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "BLOCKED", "start": "2026-11-11T12:00", "end": "2026-11-11T09:00",
       "reason": "Private event"}
      """
    Then the response status should be 400
    And the field errors should include "end"

  Scenario: Removing a maintenance period makes the slots bookable again
    Given I send a GET request to "/api/admin/blocked-times"
    And I remember the response field "0.id" as "maintenance"
    When I send a DELETE request to "/api/admin/blocked-times/{saved:maintenance}"
    Then the response status should be 204
    Given I am logged in as "customer Ahmad"
    When I book "Eagle Park" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 201
