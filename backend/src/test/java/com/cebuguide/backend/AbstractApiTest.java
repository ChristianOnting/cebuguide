package com.cebuguide.backend;

import com.cebuguide.backend.integration.ImageStorageClient;
import com.cebuguide.backend.model.Spot;
import com.cebuguide.backend.repository.CategoryRepository;
import com.cebuguide.backend.repository.SpotRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared set-up for the API tests. The real application starts with an in-memory database (profile "test"),
 * and the outside photo service is replaced by a mock, so the tests need no internet and no secrets.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractApiTest {

    protected static final String ADMIN_EMAIL = "admin@cebuguide.local";
    protected static final String ADMIN_PASSWORD = "TestAdmin12345";
    protected static final String PASSWORD = "Tourist12345";

    @Autowired
    protected WebApplicationContext context;
    @Autowired
    protected SpotRepository spotRepository;
    @Autowired
    protected CategoryRepository categoryRepository;

    /** Replaces Cloudinary: tests decide whether the photo service works or fails. */
    @MockitoBean
    protected ImageStorageClient imageStorage;

    protected MockMvc mvc;

    @BeforeEach
    void setUpMockMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    protected static String uniqueEmail() {
        return "user" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected static String futureDate(int daysFromToday) {
        return LocalDate.now(ZoneId.of("Asia/Manila")).plusDays(daysFromToday).toString();
    }

    protected void register(String email, String password) throws Exception {
        String body = "{\"name\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is2xxSuccessful());
    }

    protected String login(String email, String password) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    /** Registers a new tourist and returns a login token for that tourist. */
    protected String newTouristToken() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        return login(email, PASSWORD);
    }

    protected String adminToken() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    protected Spot anActiveSpot() {
        return spotRepository.findAll().stream().filter(Spot::isActive).findFirst().orElseThrow();
    }

    /** Adds simple active spots straight to the database, to have enough rows for the paging tests. */
    protected void addSpots(int count) {
        var category = categoryRepository.findAll().get(0);
        String run = UUID.randomUUID().toString().substring(0, 6);
        for (int i = 1; i <= count; i++) {
            Spot s = new Spot();
            s.setName("Paging Test Spot " + run + "-" + i);
            s.setDescription("A spot created by an automated test.");
            s.setAddress("Test address");
            s.setCategory(category);
            s.setLatitude(new BigDecimal("10.300000"));
            s.setLongitude(new BigDecimal("123.900000"));
            spotRepository.save(s);
        }
    }

    /** A new active spot, so a test that adds photos does not depend on what other tests did. */
    protected Spot newSpot() {
        var category = categoryRepository.findAll().get(0);
        Spot s = new Spot();
        s.setName("Photo Test Spot " + UUID.randomUUID().toString().substring(0, 8));
        s.setDescription("A spot created by an automated test.");
        s.setAddress("Test address");
        s.setCategory(category);
        s.setLatitude(new BigDecimal("10.300000"));
        s.setLongitude(new BigDecimal("123.900000"));
        return spotRepository.save(s);
    }

    protected static long idOf(String json, String path) {
        return ((Number) JsonPath.read(json, path)).longValue();
    }
}
