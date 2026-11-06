@FR-09
Feature: FR-09 Calculate booking price
  As a customer
  I want the system to calculate the price of a reservation from the pitch rate and pricing rules
  So that I know the exact amount before I book

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario Outline: Price quote applies the pitch rate and the matching pricing rules
    When I send a GET request to "/api/pitches/{pitch:<pitch>}/quote?date=<date>&startTime=<time>&duration=<minutes>"
    Then the response status should be 200
    And the response field "totalPrice" should be "<price>"
    And the response field "currency" should be "JOD"

    Examples:
      | pitch         | date       | time  | minutes | price  | rule applied                 |
      | Falcon Arena  | 2026-11-10 | 14:00 | 60      | 25.00  | standard rate                |
      | Falcon Arena  | 2026-11-14 | 14:00 | 60      | 30.00  | weekend +20%                 |
      | Falcon Arena  | 2026-11-10 | 19:00 | 60      | 28.75  | peak hours +15%              |
      | Falcon Arena  | 2026-11-13 | 19:00 | 60      | 33.75  | weekend and peak +35%        |
      | Falcon Arena  | 2026-11-10 | 09:00 | 60      | 20.00  | morning saver promotion -20% |
      | Royal Stadium | 2026-11-10 | 14:00 | 120     | 240.00 | two hours at 120.00/h        |

  Scenario: The created booking stores the same price as the quote
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-13" at "19:00" for 60 minutes
    Then the response status should be 201
    And the response field "totalPrice" should be "33.75"

  Scenario: A quote for a duration that is not allowed is rejected
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/quote?date=2026-11-10&startTime=14:00&duration=45"
    Then the response status should be 400
    And the error code should be "INVALID_DURATION"

  Scenario: A pricing rule added by the administrator changes the quote
    Given I am logged in as "the administrator"
    And I send a POST request to "/api/admin/pricing-rules" with:
      """
      {"name": "Falcon special", "type": "PROMOTION", "pitchId": {pitch:Falcon Arena}, "percentChange": 10}
      """
    And the response status should be 201
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/quote?date=2026-11-10&startTime=14:00&duration=60"
    Then the response field "totalPrice" should be "27.50"
