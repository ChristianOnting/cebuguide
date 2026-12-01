package com.cebuguide.backend.controller;

import com.cebuguide.backend.dto.CategoryRef;
import com.cebuguide.backend.dto.PagedSpots;
import com.cebuguide.backend.dto.SpotOption;
import com.cebuguide.backend.dto.SpotResponse;
import com.cebuguide.backend.dto.SpotSummary;
import com.cebuguide.backend.model.Spot;
import com.cebuguide.backend.repository.CategoryRepository;
import com.cebuguide.backend.service.SpotService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The spot directory. These GET endpoints are public: guests and logged-in users can browse spots (FR-001 to FR-007). */
@RestController
@RequestMapping("/api")
public class PublicSpotController {

    private final SpotService spotService;
    private final CategoryRepository categories;

    public PublicSpotController(SpotService spotService, CategoryRepository categories) {
        this.spotService = spotService;
        this.categories = categories;
    }

    @GetMapping("/spots")
    public PagedSpots list(@RequestParam(name = "q", required = false) String keyword,
                           @RequestParam(name = "categoryId", required = false) Long categoryId,
                           @RequestParam(name = "sort", defaultValue = "asc") String sort,
                           @RequestParam(name = "page", defaultValue = "0") int page) {
        Page<Spot> result = spotService.publicSearch(keyword, categoryId, sort, page);
        return new PagedSpots(result.getContent().stream().map(SpotSummary::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalPages(), result.getTotalElements());
    }

    /** Names of all active spots, for the "add a spot" drop-down in the planner. */
    @GetMapping("/spots/options")
    public List<SpotOption> options() {
        return spotService.activeOptions().stream().map(SpotOption::from).toList();
    }

    @GetMapping("/spots/{id}")
    public SpotResponse get(@PathVariable Long id) {
        return SpotResponse.from(spotService.getActive(id));
    }

    @GetMapping("/categories")
    public List<CategoryRef> listCategories() {
        return categories.findAllByOrderByNameAsc().stream().map(CategoryRef::from).toList();
    }
}
