@FR-05
Feature: FR-05 Search and filter pitches
  As a customer
  I want to search pitches by name, size, surface, price and free time
  So that I quickly find a pitch that suits my game

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Search by part of the pitch name
    When I send a GET request to "/api/pitches?q=falcon"
    Then the response status should be 200
    And the response should contain 1 item
    And the response field "0.name" should be "Falcon Arena"

  Scenario: Filter by pitch size
    When I send a GET request to "/api/pitches?size=FIVE_A_SIDE"
    Then the response should contain 2 items
    And every item should have "size" equal to "FIVE_A_SIDE"

  Scenario: Combine size, surface and maximum price filters
    When I send a GET request to "/api/pitches?size=SEVEN_A_SIDE&surface=ARTIFICIAL_TURF&maxPrice=40"
    Then the response should contain 1 item
    And the response field "0.name" should be "Olive Grove Pitch"

  Scenario: Only pitches free at the requested time are returned
    When I send a GET request to "/api/pitches?date=2026-11-12&startTime=10:00&duration=60&onlyAvailable=true"
    Then the response should contain 4 items
    And no item should have "name" equal to "Eagle Park"

  Scenario: A minimum price above the maximum price is rejected
    When I send a GET request to "/api/pitches?minPrice=50&maxPrice=20"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "minPrice"

  Scenario: An unknown size value is rejected
    When I send a GET request to "/api/pitches?size=HUGE"
    Then the response status should be 400
    And the error code should be "MALFORMED_REQUEST"

  Scenario: A duration cannot be used without a start time
    When I send a GET request to "/api/pitches?date=2026-11-10&duration=60"
    Then the response status should be 400
    And the field errors should include "startTime"
