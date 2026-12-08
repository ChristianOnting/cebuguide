package com.cebuguide.backend;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The spot directory (public) and spot management (administrator). */
class SpotApiTest extends AbstractApiTest {

    private String spotJson(String name, String latitude, String longitude) {
        long categoryId = categoryRepository.findAll().get(0).getId();
        return "{\"name\":\"" + name + "\",\"description\":\"A test spot.\",\"categoryId\":" + categoryId
                + ",\"address\":\"Test address\",\"latitude\":" + latitude + ",\"longitude\":" + longitude + ",\"indoor\":false}";
    }

    @Test
    void directoryIsPublicAndSplitIntoPagesOf12() throws Exception {
        addSpots(15);
        mvc.perform(get("/api/spots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(12))
                .andExpect(jsonPath("$.items.length()").value(12))
                .andExpect(jsonPath("$.totalPages").value(greaterThanOrEqualTo(2)));
        mvc.perform(get("/api/spots").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.items.length()").value(greaterThan(0)));
    }

    @Test
    void searchByKeyword_findsTheMatchingSpot() throws Exception {
        mvc.perform(get("/api/spots").param("q", "Magellan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Magellan's Cross"));
    }

    @Test
    void searchWithNoMatch_returnsAnEmptyList() throws Exception {
        mvc.perform(get("/api/spots").param("q", "zzzz-no-such-spot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void unknownSpot_returns404() throws Exception {
        mvc.perform(get("/api/spots/99999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void administratorCreatesAValidSpot_returns201() throws Exception {
        mvc.perform(post("/api/admin/spots").header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON).content(spotJson("Valid Test Spot " + uniqueEmail(), "10.30", "123.90")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void spotOutsideCebu_returns400() throws Exception {
        mvc.perform(post("/api/admin/spots").header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON).content(spotJson("Far Away " + uniqueEmail(), "5", "5")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.latitude").exists());
    }

    @Test
    void spotWithAnExistingName_returns409() throws Exception {
        mvc.perform(post("/api/admin/spots").header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON).content(spotJson("Magellan's Cross", "10.30", "123.90")))
                .andExpect(status().isConflict());
    }

    @Test
    void deactivatedSpot_isHiddenFromTourists() throws Exception {
        String admin = adminToken();
        String created = mvc.perform(post("/api/admin/spots").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(spotJson("To Hide " + uniqueEmail(), "10.30", "123.90")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = idOf(created, "$.id");

        mvc.perform(get("/api/spots/" + id)).andExpect(status().isOk());
        mvc.perform(post("/api/admin/spots/" + id + "/deactivate").header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/spots/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void administratorUserListIsPaged() throws Exception {
        for (int i = 0; i < 22; i++) {
            register(uniqueEmail(), PASSWORD);
        }
        mvc.perform(get("/api/admin/users").header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(20))
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.totalPages").value(greaterThanOrEqualTo(2)));
    }
}
