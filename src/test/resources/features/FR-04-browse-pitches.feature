@FR-04
Feature: FR-04 Browse available pitches
  As a visitor or customer
  I want to see the list of pitches offered by the facility
  So that I can choose where to play

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor sees every active pitch
    When I send a GET request to "/api/pitches"
    Then the response status should be 200
    And the response should contain 5 items
    And an item should have "name" equal to "Falcon Arena"
    And every item should have "active" equal to "true"

  Scenario: Inactive pitches are hidden from customers
    When I send a GET request to "/api/pitches"
    Then no item should have "name" equal to "Training Ground B"

  Scenario: A pitch deactivated by the administrator disappears from the list
    Given I am logged in as "the administrator"
    And I send a PATCH request to "/api/admin/pitches/{pitch:Olive Grove Pitch}/status" with:
      """
      {"enabled": false}
      """
    When I send a GET request to "/api/pitches"
    Then the response should contain 4 items
    And no item should have "name" equal to "Olive Grove Pitch"

  Scenario: Only pitches with free slots are listed for a chosen date
    When I send a GET request to "/api/pitches?date=2026-11-09&onlyAvailable=true"
    Then the response status should be 200
    And the response should contain 5 items

  Scenario: No pitch is offered for a date in the past
    When I send a GET request to "/api/pitches?date=2026-11-08&onlyAvailable=true"
    Then the response status should be 200
    And the response should contain 0 items
