package com.example.travel.planner;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * Target type for structured output. Spring AI turns this record into a JSON schema, adds it to the prompt and
 * maps the model's JSON reply back onto the record. {@link JsonPropertyDescription} texts end up in the schema
 * and help the model fill each field correctly.
 */
public record TripPlan(
        @JsonPropertyDescription("City or region of the trip") String destination,
        @JsonPropertyDescription("Number of days, the same as requested") int days,
        @JsonPropertyDescription("Best time of year to visit, in a few words") String bestSeason,
        @JsonPropertyDescription("One entry per day, in order") List<DayPlan> itinerary,
        @JsonPropertyDescription("Five to eight items worth packing") List<String> packingList,
        @JsonPropertyDescription("Rough total budget per person in euros, excluding flights") int estimatedBudgetEur) {

    /** One day of the itinerary. */
    public record DayPlan(
            @JsonPropertyDescription("Day number, starting at 1") int day,
            @JsonPropertyDescription("Short title for the day, without the day number") String title,
            @JsonPropertyDescription("Two to four activities") List<String> activities) {
    }
}
