package com.cebuguide.backend.service;

import com.cebuguide.backend.dto.AddStopRequest;
import com.cebuguide.backend.dto.ItineraryDetail;
import com.cebuguide.backend.dto.ItineraryRequest;
import com.cebuguide.backend.dto.ItinerarySummary;
import com.cebuguide.backend.exception.ConflictException;
import com.cebuguide.backend.exception.FieldValidationException;
import com.cebuguide.backend.exception.ForbiddenException;
import com.cebuguide.backend.exception.NotFoundException;
import com.cebuguide.backend.model.Itinerary;
import com.cebuguide.backend.model.ItineraryDay;
import com.cebuguide.backend.model.ItineraryStop;
import com.cebuguide.backend.model.Spot;
import com.cebuguide.backend.model.User;
import com.cebuguide.backend.repository.ItineraryRepository;
import com.cebuguide.backend.repository.SpotRepository;
import com.cebuguide.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Itinerary planner (FR-027 to FR-038). Every method receives the id of the logged-in user, taken from
 * the login token, and refuses to read or change an itinerary that belongs to someone else (FR-035).
 */
@Service
public class ItineraryService {

    private final ItineraryRepository itineraries;
    private final UserRepository users;
    private final SpotRepository spots;
    private final ZoneId zone;

    public ItineraryService(ItineraryRepository itineraries, UserRepository users, SpotRepository spots,
                            @Value("${app.timezone:Asia/Manila}") String timezone) {
        this.itineraries = itineraries;
        this.users = users;
        this.spots = spots;
        this.zone = ZoneId.of(timezone);
    }

    // ---------------------------------------------------------------- itineraries

    @Transactional(readOnly = true)
    public List<ItinerarySummary> list(Long userId) {
        return itineraries.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(it -> new ItinerarySummary(it.getId(), it.getTitle(), it.getStartDate(),
                        it.getStartDate().plusDays(it.getNumDays() - 1L), it.getNumDays(),
                        it.getDays().stream().mapToInt(d -> d.getStops().size()).sum(), it.getUpdatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ItineraryDetail get(Long userId, Long id) {
        return ItineraryDetail.from(owned(userId, id));
    }

    @Transactional
    public ItineraryDetail create(Long userId, ItineraryRequest request) {
        requireNotInPast(request.startDate());
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("Account not found."));
        Itinerary itinerary = new Itinerary();
        itinerary.setUser(user);
        itinerary.setTitle(request.title().trim());
        itinerary.setStartDate(request.startDate());
        itinerary.setNumDays(request.numDays());
        for (int n = 1; n <= request.numDays(); n++) {
            itinerary.addDay(new ItineraryDay(n, request.startDate().plusDays(n - 1L)));
        }
        return ItineraryDetail.from(itineraries.saveAndFlush(itinerary));
    }

    @Transactional
    public ItineraryDetail update(Long userId, Long id, ItineraryRequest request) {
        Itinerary itinerary = owned(userId, id);
        if (!request.startDate().equals(itinerary.getStartDate())) {
            requireNotInPast(request.startDate());
        }
        int newDays = request.numDays();
        if (newDays < itinerary.getNumDays()) {
            int stopsToRemove = itinerary.getDays().stream()
                    .filter(d -> d.getDayNumber() > newDays)
                    .mapToInt(d -> d.getStops().size()).sum();
            if (stopsToRemove > 0 && !Boolean.TRUE.equals(request.confirmRemoval())) {
                throw new ConflictException("numDays", "Reducing the number of days will remove " + stopsToRemove
                        + " stop(s) from the days that are cut. Confirm to continue.");
            }
            itinerary.getDays().removeIf(d -> d.getDayNumber() > newDays);
        } else {
            for (int n = itinerary.getNumDays() + 1; n <= newDays; n++) {
                itinerary.addDay(new ItineraryDay(n, request.startDate().plusDays(n - 1L)));
            }
        }
        itinerary.setTitle(request.title().trim());
        itinerary.setStartDate(request.startDate());
        itinerary.setNumDays(newDays);
        itinerary.getDays().forEach(d -> d.setTravelDate(request.startDate().plusDays(d.getDayNumber() - 1L)));
        itinerary.touch();
        return ItineraryDetail.from(itineraries.saveAndFlush(itinerary));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        itineraries.delete(owned(userId, id));
    }

    // ---------------------------------------------------------------- stops

    @Transactional
    public ItineraryDetail addStop(Long userId, Long id, AddStopRequest request) {
        Itinerary itinerary = owned(userId, id);
        ItineraryDay day = dayOf(itinerary, request.dayId());
        Spot spot = spots.findById(request.spotId()).orElseThrow(() -> new NotFoundException("Spot not found."));
        if (!spot.isActive()) {
            throw new FieldValidationException("spotId", "This spot is no longer available.");
        }
        requireNotOnDay(day, spot.getId());
        day.addStop(new ItineraryStop(spot, day.getStops().size() + 1, null));
        itinerary.touch();
        return ItineraryDetail.from(itineraries.saveAndFlush(itinerary));
    }

    @Transactional
    public ItineraryDetail removeStop(Long userId, Long id, Long stopId) {
        Itinerary itinerary = owned(userId, id);
        ItineraryDay day = dayOfStop(itinerary, stopId);
        day.getStops().removeIf(s -> s.getId().equals(stopId));
        renumber(day);
        itinerary.touch();
        return ItineraryDetail.from(itineraries.saveAndFlush(itinerary));
    }

    /** The new order must contain exactly the stops that are on the day (FR-030). */
    @Transactional
    public ItineraryDetail reorder(Long userId, Long id, Long dayId, List<Long> stopIds) {
        Itinerary itinerary = owned(userId, id);
        ItineraryDay day = dayOf(itinerary, dayId);
        Set<Long> current = new HashSet<>();
        day.getStops().forEach(s -> current.add(s.getId()));
        if (stopIds.size() != current.size() || !current.equals(new HashSet<>(stopIds))) {
            throw new FieldValidationException("stopIds", "The new order must list every stop of the day exactly once.");
        }
        for (int i = 0; i < stopIds.size(); i++) {
            Long stopId = stopIds.get(i);
            int order = i + 1;
            day.getStops().stream().filter(s -> s.getId().equals(stopId)).findFirst().ifPresent(s -> s.setStopOrder(order));
        }
        itinerary.touch();
        return ItineraryDetail.from(itineraries.saveAndFlush(itinerary));
    }

    /** Moves a stop to the end of another day of the same itinerary (FR-036). */
    @Transactional
    public ItineraryDetail moveStop(Long userId, Long id, Long stopId, Long targetDayId) {
        Itinerary itinerary = owned(userId, id);
        ItineraryDay from = dayOfStop(itinerary, stopId);
        ItineraryDay to = dayOf(itinerary, targetDayId);
        if (from.getId().equals(to.getId())) {
            throw new FieldValidationException("dayId", "The stop is already on that day.");
        }
        ItineraryStop stop = from.getStops().stream().filter(s -> s.getId().equals(stopId)).findFirst().orElseThrow();
        requireNotOnDay(to, stop.getSpot().getId());
        ItineraryStop moved = new ItineraryStop(stop.getSpot(), to.getStops().size() + 1, stop.getNote());
        from.getStops().remove(stop);
        renumber(from);
        to.addStop(moved);
        itinerary.touch();
        return ItineraryDetail.from(itineraries.saveAndFlush(itinerary));
    }

    @Transactional
    public ItineraryDetail updateNote(Long userId, Long id, Long stopId, String note) {
        Itinerary itinerary = owned(userId, id);
        ItineraryDay day = dayOfStop(itinerary, stopId);
        ItineraryStop stop = day.getStops().stream().filter(s -> s.getId().equals(stopId)).findFirst().orElseThrow();
        stop.setNote(note == null || note.isBlank() ? null : note.trim());
        itinerary.touch();
        return ItineraryDetail.from(itineraries.saveAndFlush(itinerary));
    }

    /** The spots that can be added to an itinerary. */
    @Transactional(readOnly = true)
    public List<Spot> activeSpots() {
        return spots.findByActiveTrueOrderByNameAsc();
    }

    // ---------------------------------------------------------------- helpers

    /** FR-035: another tourist's itinerary is never returned or changed. */
    private Itinerary owned(Long userId, Long id) {
        Itinerary itinerary = itineraries.findById(id).orElseThrow(() -> new NotFoundException("Itinerary not found."));
        if (!itinerary.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You can only view and change your own itineraries.");
        }
        return itinerary;
    }

    private static ItineraryDay dayOf(Itinerary itinerary, Long dayId) {
        return itinerary.getDays().stream().filter(d -> d.getId().equals(dayId)).findFirst()
                .orElseThrow(() -> new FieldValidationException("dayId", "Choose a valid day of this itinerary."));
    }

    private static ItineraryDay dayOfStop(Itinerary itinerary, Long stopId) {
        Optional<ItineraryDay> day = itinerary.getDays().stream()
                .filter(d -> d.getStops().stream().anyMatch(s -> s.getId().equals(stopId))).findFirst();
        return day.orElseThrow(() -> new NotFoundException("Stop not found in this itinerary."));
    }

    private static void requireNotOnDay(ItineraryDay day, Long spotId) {
        if (day.getStops().stream().anyMatch(s -> s.getSpot().getId().equals(spotId))) {
            throw new ConflictException("spotId", "This spot is already on Day " + day.getDayNumber() + ".");
        }
    }

    private static void renumber(ItineraryDay day) {
        List<ItineraryStop> ordered = new ArrayList<>(day.getStops());
        ordered.sort((a, b) -> Integer.compare(a.getStopOrder(), b.getStopOrder()));
        for (int i = 0; i < ordered.size(); i++) {
            ordered.get(i).setStopOrder(i + 1);
        }
    }

    private void requireNotInPast(LocalDate startDate) {
        if (startDate.isBefore(LocalDate.now(zone))) {
            throw new FieldValidationException("startDate", "Start date cannot be in the past.");
        }
    }
}
