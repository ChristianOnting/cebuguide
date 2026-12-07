package com.cebuguide.backend.service;

import com.cebuguide.backend.exception.ConflictException;
import com.cebuguide.backend.exception.FieldValidationException;
import com.cebuguide.backend.exception.NotFoundException;
import com.cebuguide.backend.integration.ImageStorageClient;
import com.cebuguide.backend.integration.ImageStorageClient.StoredImage;
import com.cebuguide.backend.model.Spot;
import com.cebuguide.backend.model.SpotPhoto;
import com.cebuguide.backend.repository.SpotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Photos of a spot (FR-012, FR-013). The server checks type and size before anything is sent to Cloudinary (NFR-011). */
@Service
public class PhotoService {

    private static final Logger log = LoggerFactory.getLogger(PhotoService.class);
    static final long MAX_BYTES = 5L * 1024 * 1024;

    private final SpotRepository spots;
    private final ImageStorageClient storage;
    private final int maxPerSpot;

    public PhotoService(SpotRepository spots, ImageStorageClient storage,
                        @Value("${app.photos.max-per-spot:6}") int maxPerSpot) {
        this.spots = spots;
        this.storage = storage;
        this.maxPerSpot = maxPerSpot;
    }

    @Transactional
    public Spot addPhoto(Long spotId, MultipartFile file) {
        Spot spot = spots.findById(spotId).orElseThrow(() -> new NotFoundException("Spot not found."));
        if (file == null || file.isEmpty()) {
            throw new FieldValidationException("file", "Choose a JPG or PNG file.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new FieldValidationException("file", "The file is too large. The maximum size is 5 MB.");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new FieldValidationException("file", "The file could not be read.");
        }
        // The real content is checked, not the file name or the type the browser claims.
        String type = detectType(data);
        if (type == null) {
            throw new FieldValidationException("file", "Only JPG or PNG images are accepted.");
        }
        if (spot.getPhotos().size() >= maxPerSpot) {
            throw new ConflictException("file", "A spot can have at most " + maxPerSpot + " photos. Remove one first.");
        }

        StoredImage stored = storage.upload(data, "photo." + (type.equals("png") ? "png" : "jpg"), "image/" + type);
        try {
            int nextOrder = spot.getPhotos().stream().mapToInt(SpotPhoto::getSortOrder).max().orElse(0) + 1;
            spot.addPhoto(new SpotPhoto(stored.publicId(), stored.url(), nextOrder));
            return spots.saveAndFlush(spot);
        } catch (RuntimeException e) {
            // The image is already in Cloudinary but could not be saved: clean it up so it is not left behind.
            try {
                storage.delete(stored.publicId());
            } catch (RuntimeException cleanup) {
                log.warn("Could not clean up Cloudinary image {}: {}", stored.publicId(), cleanup.getMessage());
            }
            throw e;
        }
    }

    @Transactional
    public Spot removePhoto(Long spotId, Long photoId) {
        Spot spot = spots.findById(spotId).orElseThrow(() -> new NotFoundException("Spot not found."));
        SpotPhoto photo = spot.getPhotos().stream().filter(p -> p.getId().equals(photoId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Photo not found."));
        String publicId = photo.getPublicId();
        spot.getPhotos().remove(photo);
        Spot saved = spots.saveAndFlush(spot);
        try {
            storage.delete(publicId);
        } catch (RuntimeException e) {
            // The photo is gone from the spot; a leftover copy in Cloudinary is only logged.
            log.warn("Photo {} was removed from the spot but not from Cloudinary: {}", publicId, e.getMessage());
        }
        return saved;
    }

    /** Returns "jpeg" or "png" when the bytes start like that kind of file, otherwise null. */
    static String detectType(byte[] d) {
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "jpeg";
        }
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "png";
        }
        return null;
    }
}
