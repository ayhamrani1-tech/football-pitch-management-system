@FR-20
Feature: FR-20 Reports
  As the facility manager
  I want booking, revenue, utilisation and customer activity reports for a chosen period
  So that I can measure how the facility performs

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has a COMPLETED booking at "Falcon Arena" starting "2026-11-02T18:00" for 60 minutes with payment PAID
    And "customer Lina" has a COMPLETED booking at "Royal Stadium" starting "2026-11-03T18:00" for 120 minutes with payment PAID
    And "customer Ahmad" has a CANCELLED booking at "Falcon Arena" starting "2026-11-04T18:00" for 60 minutes with payment UNPAID
    And "customer Lina" has a CONFIRMED booking at "Eagle Park" starting "2026-11-05T18:00" for 60 minutes with payment UNPAID

  Scenario: The manager views a daily report for one week
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-07&granularity=DAILY"
    Then the response status should be 200
    And the response field "totals.totalBookings" should be "4"
    And the response field "totals.cancelled" should be "1"
    And the response field "totals.revenue" should be "100.00"
    And the response field "trend" should contain 7 items
    And the response field "utilization" should contain 6 items

  Scenario: The report can be grouped by month
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-10-01&to=2026-11-30&granularity=MONTHLY"
    Then the response status should be 200
    And the response field "trend" should contain 2 items
    And the response field "trend.1.period" should be "2026-11"

  Scenario: A period whose end is before its start is rejected
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-11-07&to=2026-11-01"
    Then the response status should be 400
    And the field errors should include "to"

  Scenario: A period longer than 366 days is rejected
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-01-01&to=2027-01-02&granularity=MONTHLY"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"

  Scenario: An employee without the view-reports permission cannot see reports
    Given I am logged in as "employee Rami"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-07"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"
