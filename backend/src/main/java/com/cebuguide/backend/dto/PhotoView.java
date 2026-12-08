package com.cebuguide.backend.dto;

import com.cebuguide.backend.model.SpotPhoto;

/** A photo as the browser sees it: id (for removing it) and optimized image addresses. */
public record PhotoView(Long id, String url, String thumbUrl) {

    public static PhotoView from(SpotPhoto p) {
        return new PhotoView(p.getId(), ImageUrls.optimized(p.getUrl(), 1200), ImageUrls.optimized(p.getUrl(), 300));
    }
}
