package com.cebuguide.backend.dto;

import com.cebuguide.backend.model.Spot;

/** A spot as shown in the directory list (FR-001): name, category, thumbnail, and a short excerpt. */
public record SpotSummary(Long id, String name, CategoryRef category, String excerpt, boolean indoor, String thumbnailUrl) {

    private static final int EXCERPT_LENGTH = 150;

    public static SpotSummary from(Spot s) {
        String thumbnail = s.getPhotos().isEmpty() ? null : ImageUrls.optimized(s.getPhotos().get(0).getUrl(), 600);
        return new SpotSummary(s.getId(), s.getName(), CategoryRef.from(s.getCategory()),
                excerpt(s.getDescription()), s.isIndoor(), thumbnail);
    }

    static String excerpt(String description) {
        String text = description.trim();
        if (text.length() <= EXCERPT_LENGTH) {
            return text;
        }
        return text.substring(0, EXCERPT_LENGTH - 3).stripTrailing() + "...";
    }
}
