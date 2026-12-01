package com.cebuguide.backend.controller;

import com.cebuguide.backend.dto.AddStopRequest;
import com.cebuguide.backend.dto.ItineraryDetail;
import com.cebuguide.backend.dto.ItineraryRequest;
import com.cebuguide.backend.dto.ItinerarySummary;
import com.cebuguide.backend.dto.MoveStopRequest;
import com.cebuguide.backend.dto.NoteRequest;
import com.cebuguide.backend.dto.ReorderRequest;
import com.cebuguide.backend.service.ItineraryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The itinerary planner for tourists. Only the TOURIST role can reach /api/itineraries/** (see SecurityConfig). */
@RestController
@RequestMapping("/api/itineraries")
public class ItineraryController {

    private final ItineraryService service;

    public ItineraryController(ItineraryService service) {
        this.service = service;
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    @GetMapping
    public List<ItinerarySummary> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(userId(jwt));
    }

    @PostMapping
    public ResponseEntity<ItineraryDetail> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ItineraryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(userId(jwt), request));
    }

    @GetMapping("/{id}")
    public ItineraryDetail get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(userId(jwt), id);
    }

    @PutMapping("/{id}")
    public ItineraryDetail update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody ItineraryRequest request) {
        return service.update(userId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(userId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/stops")
    public ItineraryDetail addStop(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody AddStopRequest request) {
        return service.addStop(userId(jwt), id, request);
    }

    @DeleteMapping("/{id}/stops/{stopId}")
    public ItineraryDetail removeStop(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long stopId) {
        return service.removeStop(userId(jwt), id, stopId);
    }

    @PutMapping("/{id}/days/{dayId}/order")
    public ItineraryDetail reorder(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long dayId,
                                   @Valid @RequestBody ReorderRequest request) {
        return service.reorder(userId(jwt), id, dayId, request.stopIds());
    }

    @PostMapping("/{id}/stops/{stopId}/move")
    public ItineraryDetail move(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long stopId,
                                @Valid @RequestBody MoveStopRequest request) {
        return service.moveStop(userId(jwt), id, stopId, request.dayId());
    }

    @PutMapping("/{id}/stops/{stopId}/note")
    public ItineraryDetail note(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long stopId,
                                @Valid @RequestBody NoteRequest request) {
        return service.updateNote(userId(jwt), id, stopId, request.note());
    }
}
