package com.slotrelay;

import com.jayway.jsonpath.JsonPath;
import com.slotrelay.service.CourtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Calls the API over (simulated) HTTP, including real tokens and the security rules. */
class ApiFlowTest extends IntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    CourtService courtService;

    LocalDate tomorrow = LocalDate.now().plusDays(1);
    Long courtId;
    Long slotId;

    @BeforeEach
    void createSlot() {
        courtId = courtService.createCourt("Court A").id();
        slotId = courtService.createSlots(courtId, tomorrow).get(0).id();
    }

    @Test
    void cancellingGivesTheSlotToTheFirstPersonWaiting() throws Exception {
        String asha = register("asha@example.com");
        String ravi = register("ravi@example.com");
        String meera = register("meera@example.com");

        int bookingId = idOf(send(post("/api/bookings"), asha, slotBody()).andExpect(status().isCreated()));
        send(post("/api/bookings"), ravi, slotBody()).andExpect(status().isConflict());

        send(post("/api/waitlist"), ravi, slotBody())
                .andExpect(status().isCreated()).andExpect(jsonPath("$.position").value(1));
        send(post("/api/waitlist"), meera, slotBody())
                .andExpect(status().isCreated()).andExpect(jsonPath("$.position").value(2));

        send(delete("/api/bookings/" + bookingId), asha, "").andExpect(status().isNoContent());

        send(get("/api/bookings"), ravi, "")
                .andExpect(jsonPath("$[0].slotId").value(slotId))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
        send(get("/api/waitlist"), meera, "").andExpect(jsonPath("$[0].position").value(1));
    }

    @Test
    void cancellingWithNobodyWaitingFreesTheSlot() throws Exception {
        String asha = register("asha@example.com");
        int bookingId = idOf(send(post("/api/bookings"), asha, slotBody()));
        expectSlotStatus(asha, "BOOKED");

        send(delete("/api/bookings/" + bookingId), asha, "").andExpect(status().isNoContent());

        expectSlotStatus(asha, "AVAILABLE");
    }

    @Test
    void someoneWhoLeavesTheWaitlistIsSkipped() throws Exception {
        String asha = register("asha@example.com");
        String ravi = register("ravi@example.com");
        String meera = register("meera@example.com");
        int bookingId = idOf(send(post("/api/bookings"), asha, slotBody()));
        int raviEntry = idOf(send(post("/api/waitlist"), ravi, slotBody()));
        send(post("/api/waitlist"), meera, slotBody());

        send(delete("/api/waitlist/" + raviEntry), ravi, "").andExpect(status().isNoContent());
        send(delete("/api/bookings/" + bookingId), asha, "");

        send(get("/api/bookings"), ravi, "").andExpect(jsonPath("$.length()").value(0));
        send(get("/api/bookings"), meera, "").andExpect(jsonPath("$[0].status").value("CONFIRMED"));
    }

    @Test
    void waitlistRules() throws Exception {
        String asha = register("asha@example.com");
        String ravi = register("ravi@example.com");
        send(post("/api/waitlist"), ravi, slotBody()).andExpect(status().isConflict()); // slot is free

        send(post("/api/bookings"), asha, slotBody());
        send(post("/api/waitlist"), asha, slotBody()).andExpect(status().isConflict()); // already the owner
        send(post("/api/waitlist"), ravi, slotBody()).andExpect(status().isCreated());
        send(post("/api/waitlist"), ravi, slotBody()).andExpect(status().isConflict()); // already waiting
    }

    @Test
    void securityRules() throws Exception {
        mvc.perform(get("/api/courts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/courts").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());

        String asha = register("asha@example.com");
        String ravi = register("ravi@example.com");
        send(post("/api/courts"), asha, "{\"name\": \"Court B\"}").andExpect(status().isForbidden());

        int bookingId = idOf(send(post("/api/bookings"), asha, slotBody()));
        send(delete("/api/bookings/" + bookingId), ravi, "").andExpect(status().isNotFound());
    }

    @Test
    void theWebPageOpensWithoutLoggingIn() throws Exception {
        for (String path : new String[] {"/", "/index.html", "/style.css", "/app.js"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void swaggerOpensWithoutLoggingIn() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/bookings']").exists());
    }

    @Test
    void loginAndRegistrationRules() throws Exception {
        register("asha@example.com");
        String right = "{\"email\": \"asha@example.com\", \"password\": \"password123\"}";
        String wrong = "{\"email\": \"asha@example.com\", \"password\": \"wrong-password\"}";

        send(post("/api/auth/login"), null, right).andExpect(status().isOk());
        send(post("/api/auth/login"), null, wrong).andExpect(status().isUnauthorized());
        send(post("/api/auth/register"), null, registerBody("asha@example.com", "password123"))
                .andExpect(status().isConflict());
        send(post("/api/auth/register"), null, registerBody("new@example.com", "short"))
                .andExpect(status().isBadRequest());
    }

    private void expectSlotStatus(String token, String expected) throws Exception {
        send(get("/api/courts/" + courtId + "/slots").param("date", tomorrow.toString()), token, "")
                .andExpect(jsonPath("$[0].status").value(expected));
    }

    private String register(String email) throws Exception {
        String json = send(post("/api/auth/register"), null, registerBody(email, "password123"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private String registerBody(String email, String password) {
        return "{\"name\": \"Player\", \"email\": \"" + email + "\", \"password\": \"" + password + "\"}";
    }

    private String slotBody() {
        return "{\"slotId\": " + slotId + "}";
    }

    private int idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
