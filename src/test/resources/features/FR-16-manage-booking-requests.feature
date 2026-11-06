@FR-16
Feature: FR-16 Manage booking requests
  As a staff member with booking permissions
  I want to confirm, reject, cancel, complete, reschedule and search reservations
  So that every booking request is handled correctly

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "the administrator"

  Scenario: Staff confirm a pending booking and the customer is informed
    When I send a POST request to "/api/admin/bookings/{bookingId}/confirm"
    Then the response status should be 200
    And the response field "status" should be "CONFIRMED"
    And "customer Ahmad" should have a notification of type "BOOKING_CONFIRMED"

  Scenario: Staff reject a pending booking with a reason
    When I send a POST request to "/api/admin/bookings/{bookingId}/reject" with:
      """
      {"reason": "Pitch reserved for a tournament"}
      """
    Then the response status should be 200
    And the response field "status" should be "REJECTED"
    And the response field "statusReason" should be "Pitch reserved for a tournament"

  Scenario: A rejection without a reason is refused
    When I send a POST request to "/api/admin/bookings/{bookingId}/reject"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "reason"

  Scenario: A booking that has not started cannot be completed
    Given the administrator has confirmed that booking
    When I send a POST request to "/api/admin/bookings/{bookingId}/complete"
    Then the response status should be 422
    And the error code should be "BOOKING_NOT_STARTED"

  Scenario: Staff reschedule a booking to a free slot and the price is recalculated
    When I send a POST request to "/api/admin/bookings/{bookingId}/reschedule" with:
      """
      {"date": "2026-11-12", "startTime": "14:00", "durationMinutes": 90}
      """
    Then the response status should be 200
    And the response field "startTime" should start with "2026-11-12T14:00"
    And the response field "totalPrice" should be "37.50"

  Scenario: Staff search bookings by reference
    When I send a GET request to "/api/admin/bookings?q={booking}"
    Then the response status should be 200
    And the response field "totalItems" should be "1"
    And the response field "items.0.reference" should be "{booking}"
