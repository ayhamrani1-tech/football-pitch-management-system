@FR-07
Feature: FR-07 View available time slots
  As a customer
  I want to see which 30-minute slots of a pitch are free, booked, blocked or past on a given day
  So that I can pick a time that is actually available

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Every slot of an empty day is available
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-10"
    Then the response status should be 200
    And the response field "open" should be "true"
    And the response field "slots" should contain 30 items
    And 30 slots should have status "AVAILABLE"

  Scenario: Slots covered by an existing booking are shown as booked
    Given "customer Lina" has booked "Falcon Arena" on "2026-11-10" at "18:00" for 90 minutes
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-10"
    Then 3 slots should have status "BOOKED"
    And 27 slots should have status "AVAILABLE"

  Scenario: Slots during maintenance are shown as blocked
    When I send a GET request to "/api/pitches/{pitch:Eagle Park}/availability?date=2026-11-12"
    Then the response status should be 200
    And 8 slots should have status "BLOCKED"

  Scenario: Slots that already started today are shown as past
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-09"
    Then the response field "slots.0.status" should be "PAST"
    And the response field "slots.1.status" should be "AVAILABLE"

  Scenario: A day on which the facility is closed has no slots
    Given I am logged in as "the administrator"
    And I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "SUNDAY", "open": false, "openTime": "08:00", "closeTime": "23:00"}]
      """
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-15"
    Then the response status should be 200
    And the response field "open" should be "false"
    And the response field "slots" should contain 0 items
