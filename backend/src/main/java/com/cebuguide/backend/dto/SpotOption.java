package com.cebuguide.backend.dto;

import com.cebuguide.backend.model.Spot;

/** A short entry for the "add a spot" drop-down in the planner. */
public record SpotOption(Long id, String name) {
    public static SpotOption from(Spot s) {
        return new SpotOption(s.getId(), s.getName());
    }
}
