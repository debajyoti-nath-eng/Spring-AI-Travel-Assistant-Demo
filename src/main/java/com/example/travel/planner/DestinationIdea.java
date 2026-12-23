package com.example.travel.planner;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/** One suggestion in a list of destination ideas, mapped from a JSON array (see {@link TripPlannerService#suggest}). */
public record DestinationIdea(
        @JsonPropertyDescription("City and country, for example 'Porto, Portugal'") String destination,
        @JsonPropertyDescription("One sentence on why it matches the request") String why) {
}
