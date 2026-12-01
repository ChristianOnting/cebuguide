package com.cebuguide.backend.dto;

import com.cebuguide.backend.model.Itinerary;
import com.cebuguide.backend.model.ItineraryDay;
import com.cebuguide.backend.model.ItineraryStop;
import com.cebuguide.backend.model.Spot;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** An itinerary with its days and ordered stops. */
public record ItineraryDetail(Long id, String title, LocalDate startDate, LocalDate endDate, int numDays,
                              Instant updatedAt, List<DayView> days) {

    public record DayView(Long id, int dayNumber, LocalDate date, List<StopView> stops) {
    }

    public record StopView(Long id, int order, String note, SpotBrief spot) {
    }

    /** active is false for a spot an administrator has deactivated; the planner then shows "No longer available". */
    public record SpotBrief(Long id, String name, CategoryRef category, String address, boolean active, boolean indoor) {
    }

    public static ItineraryDetail from(Itinerary it) {
        List<DayView> days = it.getDays().stream()
                .sorted(Comparator.comparingInt(ItineraryDay::getDayNumber))
                .map(ItineraryDetail::dayView).toList();
        return new ItineraryDetail(it.getId(), it.getTitle(), it.getStartDate(),
                it.getStartDate().plusDays(it.getNumDays() - 1L), it.getNumDays(), it.getUpdatedAt(), days);
    }

    private static DayView dayView(ItineraryDay d) {
        return new DayView(d.getId(), d.getDayNumber(), d.getTravelDate(),
                d.getStops().stream()
                        .sorted(Comparator.comparingInt(ItineraryStop::getStopOrder))
                        .map(ItineraryDetail::stopView).toList());
    }

    private static StopView stopView(ItineraryStop s) {
        Spot sp = s.getSpot();
        return new StopView(s.getId(), s.getStopOrder(), s.getNote(),
                new SpotBrief(sp.getId(), sp.getName(), CategoryRef.from(sp.getCategory()), sp.getAddress(),
                        sp.isActive(), sp.isIndoor()));
    }
}
