package com.cebuguide.backend.dto;

import java.time.Instant;
import java.time.LocalDate;

/** One row of the "My itineraries" list (FR-032). */
public record ItinerarySummary(Long id, String title, LocalDate startDate, LocalDate endDate, int numDays,
                               int stopCount, Instant updatedAt) {
}
