@FR-14
Feature: FR-14 Administrator login and role-based access control
  As the facility manager
  I want staff to access only the administration functions their role and permissions allow
  So that customer data and bookings are protected

  Background:
    Given the facility has been reset with its demo data

  Scenario: The administrator opens the dashboard
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 200
    And the response field "activePitches" should be "5"

  Scenario: A customer cannot open the administration portal
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: A visitor without a token is asked to authenticate
    Given I am a guest visitor
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: An employee without the manage-bookings permission cannot confirm a booking
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "receptionist Dana"
    When I send a POST request to "/api/admin/bookings/{bookingId}/confirm"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: An employee cannot use administrator-only functions
    Given I am logged in as "employee Rami"
    When I send a GET request to "/api/admin/employees"
    Then the response status should be 403

  Scenario: A new employee gets exactly the permissions granted by the administrator
    Given the administrator has created the employee "analyst@fpms.local" with permissions "VIEW_REPORTS"
    And I am logged in with email "analyst@fpms.local" and password "Employee1"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-09"
    Then the response status should be 200
    When I send a GET request to "/api/admin/bookings"
    Then the response status should be 403
