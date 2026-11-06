@FR-13
Feature: FR-13 Notifications
  As a customer
  I want to receive in-app notifications about my reservations and facility announcements
  So that I always know the status of my games

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer sees the welcome and announcement notifications
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/notifications"
    Then the response status should be 200
    And the response should contain 2 items
    And an item should have "type" equal to "WELCOME"

  Scenario: Creating a booking notifies the customer
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    Then "customer Ahmad" should have a notification of type "BOOKING_CREATED"

  Scenario: Confirming a booking notifies the customer
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And the administrator has confirmed that booking
    Then "customer Ahmad" should have a notification of type "BOOKING_CONFIRMED"

  Scenario: Customer marks every notification as read
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I send a GET request to "/api/notifications/unread-count"
    Then the response field "count" should be "2"
    When I send a POST request to "/api/notifications/read-all"
    Then the response status should be 200
    And the response field "updated" should be "2"
    When I send a GET request to "/api/notifications/unread-count"
    Then the response field "count" should be "0"

  Scenario: The administrator sends an announcement to all customers
    Given I am logged in as "the administrator"
    When I send a POST request to "/api/admin/announcements" with:
      """
      {"title": "Floodlights upgraded", "message": "All outdoor pitches now have new LED floodlights."}
      """
    Then the response status should be 200
    And the response field "recipients" should be "8"
    And "customer Lina" should have a notification of type "ANNOUNCEMENT"
