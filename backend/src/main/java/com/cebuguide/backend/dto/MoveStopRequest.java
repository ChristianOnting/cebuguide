package com.cebuguide.backend.dto;

import jakarta.validation.constraints.NotNull;

public record MoveStopRequest(@NotNull(message = "Choose a day.") Long dayId) {
}
