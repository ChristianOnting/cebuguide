package com.cebuguide.backend.service;

import com.cebuguide.backend.dto.SpotRequest;
import com.cebuguide.backend.exception.ConflictException;
import com.cebuguide.backend.exception.FieldValidationException;
import com.cebuguide.backend.exception.NotFoundException;
import com.cebuguide.backend.model.Category;
import com.cebuguide.backend.model.Spot;
import com.cebuguide.backend.repository.CategoryRepository;
import com.cebuguide.backend.repository.SpotRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class SpotService {

    /** The directory shows at most 12 spots per page (FR-006). */
    public static final int PAGE_SIZE = 12;

    /** The most spots that one admin page or one drop-down may return. */
    public static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_OPTIONS = 500;

    private static final Set<String> STATUSES = Set.of("ALL", "ACTIVE", "INACTIVE");

    private final SpotRepository spots;
    private final CategoryRepository categories;
    private final BigDecimal minLatitude;
    private final BigDecimal maxLatitude;
    private final BigDecimal minLongitude;
    private final BigDecimal maxLongitude;

    public SpotService(SpotRepository spots, CategoryRepository categories,
                       @Value("${app.spots.min-latitude:9.4}") BigDecimal minLatitude,
                       @Value("${app.spots.max-latitude:11.4}") BigDecimal maxLatitude,
                       @Value("${app.spots.min-longitude:123.2}") BigDecimal minLongitude,
                       @Value("${app.spots.max-longitude:124.5}") BigDecimal maxLongitude) {
        this.spots = spots;
        this.categories = categories;
        this.minLatitude = minLatitude;
        this.maxLatitude = maxLatitude;
        this.minLongitude = minLongitude;
        this.maxLongitude = maxLongitude;
    }

    /** All spots (active and inactive) for the administrator, optionally filtered. */
    @Transactional(readOnly = true)
    public Page<Spot> adminList(String keyword, String status, int page, int size) {
        String k = keyword == null ? "" : keyword.trim();
        String s = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("name").and(Sort.by("id")));
        return spots.adminSearch(k, STATUSES.contains(s) ? s : "ALL", pageRequest);
    }

    @Transactional(readOnly = true)
    public Spot get(Long id) {
        return find(id);
    }

    /** Directory search for tourists and guests: active spots, keyword and category together, sorted by name. */
    @Transactional(readOnly = true)
    public Page<Spot> publicSearch(String keyword, Long categoryId, String sort, int page) {
        Sort.Direction direction = "desc".equalsIgnoreCase(sort) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by(direction, "name").and(Sort.by("id")));
        return spots.publicSearch(keyword == null ? "" : keyword.trim(), categoryId == null ? 0L : categoryId, pageRequest);
    }

    @Transactional(readOnly = true)
    public List<Spot> activeOptions() {
        return spots.findByActiveTrue(PageRequest.of(0, MAX_OPTIONS, Sort.by("name"))).getContent();
    }

    /** A deactivated spot is not shown to tourists. */
    @Transactional(readOnly = true)
    public Spot getActive(Long id) {
        Spot spot = find(id);
        if (!spot.isActive()) {
            throw new NotFoundException("This spot is no longer available.");
        }
        return spot;
    }

    @Transactional
    public Spot create(SpotRequest request) {
        if (spots.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("name", "A spot with this name already exists.");
        }
        Spot spot = new Spot();
        apply(spot, request);
        return spots.save(spot);
    }

    @Transactional
    public Spot update(Long id, SpotRequest request) {
        Spot spot = find(id);
        if (spots.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new ConflictException("name", "A spot with this name already exists.");
        }
        apply(spot, request);
        return spots.save(spot);
    }

    /** Deactivating hides the spot from tourists but keeps it, so saved itineraries stay valid. */
    @Transactional
    public Spot setActive(Long id, boolean active) {
        Spot spot = find(id);
        spot.setActive(active);
        return spots.save(spot);
    }

    private void apply(Spot spot, SpotRequest request) {
        requireRange("latitude", "Latitude", request.latitude(), minLatitude, maxLatitude);
        requireRange("longitude", "Longitude", request.longitude(), minLongitude, maxLongitude);
        Category category = categories.findById(request.categoryId())
                .orElseThrow(() -> new FieldValidationException("categoryId", "Choose a valid category."));
        spot.setCategory(category);
        spot.setName(request.name().trim());
        spot.setDescription(request.description().trim());
        spot.setAddress(request.address().trim());
        spot.setLatitude(request.latitude().setScale(6, RoundingMode.HALF_UP));
        spot.setLongitude(request.longitude().setScale(6, RoundingMode.HALF_UP));
        spot.setIndoor(Boolean.TRUE.equals(request.indoor()));
    }

    private static void requireRange(String field, String label, BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            throw new FieldValidationException(field,
                    label + " must be between " + min.toPlainString() + " and " + max.toPlainString() + " (Cebu Province).");
        }
    }

    private Spot find(Long id) {
        return spots.findById(id).orElseThrow(() -> new NotFoundException("Spot not found."));
    }
}
