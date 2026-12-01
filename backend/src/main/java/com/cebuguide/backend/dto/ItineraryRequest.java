package com.cebuguide.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Create or edit an itinerary (FR-027, FR-033). confirmRemoval is used when fewer days would delete stops. */
public record ItineraryRequest(
        @NotBlank(message = "Title is required.")
        @Size(max = 100, message = "Title must be at most 100 characters.")
        String title,

        @NotNull(message = "Start date is required.")
        LocalDate startDate,

        @NotNull(message = "Number of days is required.")
        @Min(value = 1, message = "An itinerary needs at least 1 day.")
        @Max(value = 14, message = "An itinerary can have at most 14 days.")
        Integer numDays,

        Boolean confirmRemoval) {
}
