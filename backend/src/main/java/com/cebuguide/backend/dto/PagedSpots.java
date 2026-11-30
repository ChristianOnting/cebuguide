package com.cebuguide.backend.dto;

import java.util.List;

public record PagedSpots(List<SpotSummary> items, int page, int pageSize, int totalPages, long totalItems) {
}
