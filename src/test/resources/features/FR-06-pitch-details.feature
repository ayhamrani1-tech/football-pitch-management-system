@FR-06
Feature: FR-06 View pitch details
  As a customer
  I want to see the full description, photos, facilities, price and opening hours of a pitch
  So that I know exactly what I am booking

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor opens the details of an active pitch
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}"
    Then the response status should be 200
    And the response field "name" should be "Falcon Arena"
    And the response field "hourlyPrice" should be "25.00"
    And the response field "location" should be "North Wing, Golden Goal Sports Park"
    And the response field "images" should contain 2 items
    And the response field "weeklySchedule" should contain 7 items

  Scenario: Requesting a pitch that does not exist
    When I send a GET request to "/api/pitches/999"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: An inactive pitch is not shown to the public
    When I send a GET request to "/api/pitches/{pitch:Training Ground B}"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: The administrator can still open an inactive pitch
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/pitches/{pitch:Training Ground B}"
    Then the response status should be 200
    And the response field "active" should be "false"
