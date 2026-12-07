package com.cebuguide.backend.model;

import jakarta.persistence.*;

import java.time.Instant;

/** A reference to a photo stored in Cloudinary (FR-012). The image itself is not kept in our database. */
@Entity
@Table(name = "spot_photos")
public class SpotPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "photo_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "spot_id", nullable = false)
    private Spot spot;

    /** The Cloudinary public id, needed to delete the image later. */
    @Column(name = "public_id", nullable = false, length = 200)
    private String publicId;

    @Column(name = "image_url", nullable = false, length = 500)
    private String url;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SpotPhoto() {
    }

    public SpotPhoto(String publicId, String url, int sortOrder) {
        this.publicId = publicId;
        this.url = url;
        this.sortOrder = sortOrder;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Spot getSpot() { return spot; }
    public String getPublicId() { return publicId; }
    public String getUrl() { return url; }
    public int getSortOrder() { return sortOrder; }

    public void setSpot(Spot spot) { this.spot = spot; }
}
