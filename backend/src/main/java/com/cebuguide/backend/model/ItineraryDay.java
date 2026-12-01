package com.cebuguide.backend.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** One day of an itinerary, created automatically from the start date and the number of days. */
@Entity
@Table(name = "itinerary_days")
public class ItineraryDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "day_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "itinerary_id", nullable = false)
    private Itinerary itinerary;

    @Column(name = "day_number", nullable = false)
    private int dayNumber;

    @Column(name = "travel_date", nullable = false)
    private LocalDate travelDate;

    @OneToMany(mappedBy = "day", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stopOrder ASC")
    private List<ItineraryStop> stops = new ArrayList<>();

    public ItineraryDay() {
    }

    public ItineraryDay(int dayNumber, LocalDate travelDate) {
        this.dayNumber = dayNumber;
        this.travelDate = travelDate;
    }

    public void addStop(ItineraryStop stop) {
        stop.setDay(this);
        stops.add(stop);
    }

    public Long getId() { return id; }
    public Itinerary getItinerary() { return itinerary; }
    public int getDayNumber() { return dayNumber; }
    public LocalDate getTravelDate() { return travelDate; }
    public List<ItineraryStop> getStops() { return stops; }

    public void setItinerary(Itinerary itinerary) { this.itinerary = itinerary; }
    public void setTravelDate(LocalDate travelDate) { this.travelDate = travelDate; }
}
