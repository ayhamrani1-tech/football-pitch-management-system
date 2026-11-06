@FR-19
Feature: FR-19 Payments (cash at the facility or manual confirmation)
  As the facility
  I want payments to be settled in cash at the desk or by a transfer that staff verify manually
  So that no online payment is needed and every payment is confirmed by a person

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes

  Scenario: A staff member records a cash payment
    Given I am logged in as "employee Rami"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "Paid at desk"}
      """
    Then the response status should be 200
    And the response field "status" should be "PAID"
    And the response field "confirmedBy" should be "Rami Khalil"

  Scenario: A payment cannot be confirmed twice
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "Paid at desk"}
      """
    Then the response status should be 409
    And the error code should be "ALREADY_PAID"

  Scenario: The customer reports a bank transfer for verification
    Given I am logged in as "customer Ahmad"
    When I send a POST request to "/api/bookings/{booking}/payment" with:
      """
      {"note": "TRX-778812"}
      """
    Then the response status should be 200
    And the response field "status" should be "PENDING_VERIFICATION"
    And the response field "method" should be "MANUAL_TRANSFER"

  Scenario: A customer cannot mark a payment as paid
    Given I am logged in as "customer Ahmad"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "I paid"}
      """
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: A paid booking that staff cancel can be refunded
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    And I send a POST request to "/api/admin/bookings/{bookingId}/cancel" with:
      """
      {"reason": "Pitch flooded"}
      """
    When I send a POST request to "/api/admin/payments/{paymentId}/refund" with:
      """
      {"reason": "Cash returned"}
      """
    Then the response status should be 200
    And the response field "status" should be "REFUNDED"

  Scenario: A payment of an active booking cannot be refunded
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    When I send a POST request to "/api/admin/payments/{paymentId}/refund"
    Then the response status should be 422
    And the error code should be "BOOKING_STILL_ACTIVE"
