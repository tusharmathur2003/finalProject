Feature: Search tshirt and apply Boys/Kids filter on Myntra

  Background:
    Given I open the Myntra homepage

  Scenario Outline: Search <term> and filter for Boys/Kids
    When I search for "<term>"
    And I apply kids t shirt filter
    
  And I move price slider to low range
  And I open first product and add to bag
  And I go to bag

    Then I should see kids related results

    Examples:
      | term   |
      | tshirt |
