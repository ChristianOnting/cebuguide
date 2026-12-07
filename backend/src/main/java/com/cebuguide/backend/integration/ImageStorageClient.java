package com.cebuguide.backend.integration;

/** The outside photo service. Kept as an interface so the app (and the tests) do not depend on one provider. */
public interface ImageStorageClient {

    /** Uploads one image and returns where it is stored. Throws ExternalServiceException if the service fails. */
    StoredImage upload(byte[] data, String filename, String contentType);

    /** Deletes one image. Throws ExternalServiceException if the service fails. */
    void delete(String publicId);

    record StoredImage(String publicId, String url) {
    }
}
