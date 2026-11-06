@FR-11
Feature: FR-11 View booking history
  As a customer
  I want to see my upcoming, past and cancelled reservations
  So that I can keep track of my games and payments

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "18:00" for 60 minutes
    And "customer Ahmad" has a COMPLETED booking at "Royal Stadium" starting "2026-11-02T18:00" for 90 minutes with payment PAID
    And "customer Ahmad" has a CANCELLED booking at "Eagle Park" starting "2026-11-20T10:00" for 60 minutes with payment UNPAID
    And I am logged in as "customer Ahmad"

  Scenario: Customer sees all bookings
    When I send a GET request to "/api/bookings/my?scope=ALL"
    Then the response status should be 200
    And the response should contain 3 items

  Scenario Outline: Customer filters the history
    When I send a GET request to "/api/bookings/my?scope=<scope>"
    Then the response status should be 200
    And the response should contain 1 item
    And the response field "0.status" should be "<status>"

    Examples:
      | scope     | status    |
      | UPCOMING  | PENDING   |
      | PAST      | COMPLETED |
      | CANCELLED | CANCELLED |

  Scenario: Another customer's booking is not revealed
    Given "customer Ahmad" has booked "Night Owl Dome" on "2026-11-11" at "18:00" for 60 minutes
    And I am logged in as "customer Lina"
    When I send a GET request to "/api/bookings/{booking}"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: An unknown history filter is rejected
    When I send a GET request to "/api/bookings/my?scope=FUTURE"
    Then the response status should be 400
    And the error code should be "MALFORMED_REQUEST"
