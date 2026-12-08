package com.cebuguide.backend;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The core feature: the itinerary planner (FR-027 to FR-038). */
class ItineraryApiTest extends AbstractApiTest {

    private String itineraryJson(String title, String startDate, int days, boolean confirmRemoval) {
        return "{\"title\":\"" + title + "\",\"startDate\":\"" + startDate + "\",\"numDays\":" + days
                + ",\"confirmRemoval\":" + confirmRemoval + "}";
    }

    /** Creates an itinerary for the token's owner and returns the response body. */
    private String createItinerary(String token, int days) throws Exception {
        return mvc.perform(post("/api/itineraries").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(itineraryJson("Test trip", futureDate(3), days, false)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void createValidItinerary_returns201WithOneDayPerDate() throws Exception {
        String token = newTouristToken();
        mvc.perform(post("/api/itineraries").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(itineraryJson("Cebu weekend", futureDate(2), 3, false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Cebu weekend"))
                .andExpect(jsonPath("$.numDays").value(3))
                .andExpect(jsonPath("$.days.length()").value(3))
                .andExpect(jsonPath("$.days[0].dayNumber").value(1));
    }

    @Test
    void createWithEmptyTitle_returns400() throws Exception {
        String token = newTouristToken();
        mvc.perform(post("/api/itineraries").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(itineraryJson("", futureDate(2), 2, false)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void createWithMoreThan14Days_returns400() throws Exception {
        String token = newTouristToken();
        mvc.perform(post("/api/itineraries").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(itineraryJson("Too long", futureDate(2), 20, false)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.numDays").exists());
    }

    @Test
    void createWithStartDateInThePast_returns400() throws Exception {
        String token = newTouristToken();
        mvc.perform(post("/api/itineraries").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(itineraryJson("Old", "2020-01-01", 2, false)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startDate").exists());
    }

    @Test
    void anotherTouristCannotReadOrDeleteMyItinerary_returns403() throws Exception {
        String owner = newTouristToken();
        String other = newTouristToken();
        long id = idOf(createItinerary(owner, 2), "$.id");

        mvc.perform(get("/api/itineraries/" + id).header("Authorization", bearer(other)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/itineraries/" + id).header("Authorization", bearer(other)))
                .andExpect(status().isForbidden());
        // The owner still has it.
        mvc.perform(get("/api/itineraries/" + id).header("Authorization", bearer(owner)))
                .andExpect(status().isOk());
    }

    @Test
    void administratorCannotUseThePlanner_returns403() throws Exception {
        mvc.perform(get("/api/itineraries").header("Authorization", bearer(adminToken())))
                .andExpect(status().isForbidden());
    }

    @Test
    void addingTheSameSpotTwiceToOneDay_returns409() throws Exception {
        String token = newTouristToken();
        String itinerary = createItinerary(token, 2);
        long id = idOf(itinerary, "$.id");
        long dayId = idOf(itinerary, "$.days[0].id");
        String stop = "{\"dayId\":" + dayId + ",\"spotId\":" + anActiveSpot().getId() + "}";

        mvc.perform(post("/api/itineraries/" + id + "/stops").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(stop))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days[0].stops.length()").value(1));
        mvc.perform(post("/api/itineraries/" + id + "/stops").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(stop))
                .andExpect(status().isConflict());
    }

    @Test
    void reducingDaysThatHoldStops_needsConfirmation() throws Exception {
        String token = newTouristToken();
        String itinerary = createItinerary(token, 3);
        long id = idOf(itinerary, "$.id");
        long lastDayId = idOf(itinerary, "$.days[2].id");
        String stop = "{\"dayId\":" + lastDayId + ",\"spotId\":" + anActiveSpot().getId() + "}";
        mvc.perform(post("/api/itineraries/" + id + "/stops").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(stop))
                .andExpect(status().isOk());

        // Without confirmation the change is refused...
        mvc.perform(put("/api/itineraries/" + id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(itineraryJson("Test trip", futureDate(3), 1, false)))
                .andExpect(status().isConflict());
        // ...and with confirmation the days and their stops are removed.
        mvc.perform(put("/api/itineraries/" + id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(itineraryJson("Test trip", futureDate(3), 1, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(1));
    }
}
