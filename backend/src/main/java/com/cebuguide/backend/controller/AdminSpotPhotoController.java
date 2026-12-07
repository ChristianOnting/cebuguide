package com.cebuguide.backend.controller;

import com.cebuguide.backend.dto.SpotResponse;
import com.cebuguide.backend.service.PhotoService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Upload and removal of spot photos. Only administrators can reach /api/admin/** (see SecurityConfig). */
@RestController
@RequestMapping("/api/admin/spots/{spotId}/photos")
public class AdminSpotPhotoController {

    private final PhotoService photoService;

    public AdminSpotPhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SpotResponse upload(@PathVariable Long spotId, @RequestParam("file") MultipartFile file) {
        return SpotResponse.from(photoService.addPhoto(spotId, file));
    }

    @DeleteMapping("/{photoId}")
    public SpotResponse remove(@PathVariable Long spotId, @PathVariable Long photoId) {
        return SpotResponse.from(photoService.removePhoto(spotId, photoId));
    }
}
