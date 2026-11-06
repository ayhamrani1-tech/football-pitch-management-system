@FR-15
Feature: FR-15 Manage pitches
  As the administrator
  I want to add, edit, deactivate and delete pitches
  So that the catalogue always reflects the real facility

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: The administrator adds a new pitch
    When I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "Practice Cage", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING", "FLOODLIGHTS"], "active": true}
      """
    Then the response status should be 201
    And the response field "name" should be "Practice Cage"
    And the response field "hourlyPrice" should be "30.00"

  Scenario: A pitch name must be unique
    When I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "falcon arena", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING"], "active": true}
      """
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "name"

  Scenario: The administrator changes the hourly price
    When I send a PUT request to "/api/admin/pitches/{pitch:Falcon Arena}" with:
      """
      {"name": "Falcon Arena", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 27.50,
       "openTime": "08:00", "closeTime": "23:00", "facilities": ["PARKING", "FLOODLIGHTS"], "active": true}
      """
    Then the response status should be 200
    And the response field "hourlyPrice" should be "27.50"

  Scenario: A deactivated pitch can no longer be booked
    When I send a PATCH request to "/api/admin/pitches/{pitch:Royal Stadium}/status" with:
      """
      {"enabled": false}
      """
    Then the response status should be 200
    And the response field "active" should be "false"
    Given I am logged in as "customer Ahmad"
    When I book "Royal Stadium" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "PITCH_INACTIVE"

  Scenario: A pitch with upcoming bookings cannot be deleted
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    When I send a DELETE request to "/api/admin/pitches/{pitch:Falcon Arena}"
    Then the response status should be 409
    And the error code should be "PITCH_HAS_UPCOMING_BOOKINGS"

  Scenario: A new pitch without bookings can be deleted
    Given I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "Temporary Pitch", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING"], "active": true}
      """
    And I remember the response field "id" as "newPitch"
    When I send a DELETE request to "/api/admin/pitches/{saved:newPitch}"
    Then the response status should be 204
