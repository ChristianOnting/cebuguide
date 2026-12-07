package com.cebuguide.backend.dto;

/** Cloudinary delivers smaller, automatically optimized images when the options are placed in the address (NFR-005). */
public final class ImageUrls {

    private static final String MARKER = "/upload/";

    private ImageUrls() {
    }

    public static String optimized(String url, int width) {
        int i = url.indexOf(MARKER);
        if (i < 0) {
            return url;
        }
        int cut = i + MARKER.length();
        return url.substring(0, cut) + "f_auto,q_auto,c_limit,w_" + width + "/" + url.substring(cut);
    }
}
