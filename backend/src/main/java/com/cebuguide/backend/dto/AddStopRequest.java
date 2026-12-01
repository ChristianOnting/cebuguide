package com.cebuguide.backend.dto;

import jakarta.validation.constraints.NotNull;

public record AddStopRequest(
        @NotNull(message = "Choose a day.") Long dayId,
        @NotNull(message = "Choose a spot.") Long spotId) {
}
