package com.cebuguide.backend.model;

import jakarta.persistence.*;

/** A spot placed on a day of an itinerary, in visiting order. The same spot cannot appear twice on one day (FR-037). */
@Entity
@Table(name = "itinerary_stops",
        uniqueConstraints = @UniqueConstraint(name = "uk_stop_day_spot", columnNames = {"day_id", "spot_id"}))
public class ItineraryStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "stop_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "day_id", nullable = false)
    private ItineraryDay day;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "spot_id", nullable = false)
    private Spot spot;

    @Column(name = "stop_order", nullable = false)
    private int stopOrder;

    @Column(length = 200)
    private String note;

    public ItineraryStop() {
    }

    public ItineraryStop(Spot spot, int stopOrder, String note) {
        this.spot = spot;
        this.stopOrder = stopOrder;
        this.note = note;
    }

    public Long getId() { return id; }
    public ItineraryDay getDay() { return day; }
    public Spot getSpot() { return spot; }
    public int getStopOrder() { return stopOrder; }
    public String getNote() { return note; }

    public void setDay(ItineraryDay day) { this.day = day; }
    public void setStopOrder(int stopOrder) { this.stopOrder = stopOrder; }
    public void setNote(String note) { this.note = note; }
}
