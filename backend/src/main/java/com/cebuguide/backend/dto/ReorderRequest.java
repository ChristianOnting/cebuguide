package com.cebuguide.backend.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReorderRequest(@NotNull(message = "The new order is required.") List<Long> stopIds) {
}
