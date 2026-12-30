package com.fpms.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fpms.support.TestDataResetter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end journeys over real HTTP against the embedded server (random port): the complete customer and
 * administrator workflows from the assignment, including the static pages the browser loads.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
@ActiveProfiles("test")
@DisplayName("End-to-end user journeys over HTTP")
class UserJourneyEndToEndTest {

    private static final String DAY = "2026-11-11";

    @LocalServerPort
    private int port;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private TestDataResetter resetter;

    private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();

    private record Res(int status, JsonNode json, String raw, String contentType) {
    }

    @BeforeEach
    void reset() {
        resetter.reset();
    }

    @Test
    void customerJourney() throws Exception {
        // The browser can load the customer pages and their scripts.
        for (String page : List.of("/", "/pitches.html", "/pitch.html", "/register.html", "/login.html", "/account.html",
                "/booking.html", "/js/core.js", "/css/styles.css")) {
            Res r = send("GET", page, null, null);
            assertEquals(200, r.status(), page);
        }

        // 1. Register.
        Res reg = send("POST", "/api/auth/register", null, Map.of("fullName", "Nadia Haddad", "email", "nadia@example.com",
                "phone", "0791234500", "password", "Goal2026", "confirmPassword", "Goal2026"));
        assertEquals(201, reg.status(), reg.raw());
        assertEquals("CUSTOMER", reg.json().path("user").path("role").asText());

        // 2. Log in.
        Res login = send("POST", "/api/auth/login", null, Map.of("email", "nadia@example.com", "password", "Goal2026"));
        assertEquals(200, login.status(), login.raw());
        String token = login.json().path("token").asText();

        Res savedProfile = send("PUT", "/api/profile", token, Map.of("fullName", "Nadia Haddad",
                "phone", "0791234500", "city", "Amman", "dateOfBirth", "2000-05-01",
                "preferredPosition", "Defender"));
        assertEquals(200, savedProfile.status(), savedProfile.raw());
        Res profile = send("GET", "/api/profile", token, null);
        assertEquals(200, profile.status(), profile.raw());
        assertEquals("Amman", profile.json().path("city").asText());
        assertEquals("Defender", profile.json().path("preferredPosition").asText());

        // 3. Browse and filter pitches.
        Res all = send("GET", "/api/pitches", null, null);
        assertEquals(200, all.status());
        assertEquals(5, all.json().size(), "five active pitches are offered");
        Res fives = send("GET", "/api/pitches?size=FIVE_A_SIDE", null, null);
        assertTrue(fives.json().size() >= 1);
        fives.json().forEach(p -> assertEquals("FIVE_A_SIDE", p.path("size").asText()));
        long pitchId = idOf(all.json(), "Falcon Arena");
        Res details = send("GET", "/api/pitches/" + pitchId, null, null);
        assertEquals(200, details.status());
        assertFalse(details.json().path("images").isEmpty());

        // 4-5. Select a date and check availability.
        Res slots = send("GET", "/api/pitches/" + pitchId + "/availability?date=" + DAY, null, null);
        assertEquals(200, slots.status());
        assertEquals("AVAILABLE", statusAt(slots.json(), "19:00"));
        Res quote = send("GET", "/api/pitches/" + pitchId + "/quote?date=" + DAY + "&startTime=19:00&duration=90", null, null);
        assertEquals(200, quote.status(), quote.raw());

        // 6. Create a booking; the stored price equals the quote.
        Res booked = send("POST", "/api/bookings", token, Map.of("pitchId", pitchId, "date", DAY, "startTime", "19:00",
                "durationMinutes", 90, "notes", "Birthday game"));
        assertEquals(201, booked.status(), booked.raw());
        String ref = booked.json().path("reference").asText();
        assertEquals("PENDING", booked.json().path("status").asText());
        assertEquals(0, quote.json().path("totalPrice").decimalValue().compareTo(booked.json().path("totalPrice").decimalValue()));
        assertEquals("BOOKED", statusAt(send("GET", "/api/pitches/" + pitchId + "/availability?date=" + DAY, null, null).json(), "19:00"));

        // 7. Booking history and notification.
        Res history = send("GET", "/api/bookings/my?scope=UPCOMING", token, null);
        assertEquals(200, history.status());
        assertTrue(history.json().toString().contains(ref));
        Res notes = send("GET", "/api/notifications", token, null);
        assertTrue(notes.json().toString().contains(ref), "booking notification is delivered");

        // 8. Cancel (more than 24 h ahead) - the slot becomes available again.
        Res cancel = send("POST", "/api/bookings/" + ref + "/cancel", token, Map.of("reason", "Weather"));
        assertEquals(200, cancel.status(), cancel.raw());
        assertEquals("CANCELLED", cancel.json().path("status").asText());
        assertEquals("AVAILABLE", statusAt(send("GET", "/api/pitches/" + pitchId + "/availability?date=" + DAY, null, null).json(), "19:00"));
        assertTrue(send("GET", "/api/bookings/my?scope=CANCELLED", token, null).json().toString().contains(ref));

        // Log out - the token can no longer be used.
        assertEquals(204, send("POST", "/api/auth/logout", token, null).status());
        assertEquals(401, send("GET", "/api/bookings/my", token, null).status());
    }

    @Test
    void administratorJourney() throws Exception {
        assertEquals(200, send("GET", "/admin/", null, null).status());
        assertEquals(200, send("GET", "/admin/admin.js", null, null).status());

        // 1-2. Log in and open the dashboard.
        String admin = token("admin@fpms.local", "Admin@123");
        Res dash = send("GET", "/api/admin/dashboard", admin, null);
        assertEquals(200, dash.status(), dash.raw());
        assertEquals(6, dash.json().path("totalPitches").asLong());

        // 3. Create and edit a pitch.
        Map<String, Object> pitch = new LinkedHashMap<>();
        pitch.put("name", "Cedar Field");
        pitch.put("description", "A new 7-a-side artificial pitch next to the car park.");
        pitch.put("location", "South Wing, Golden Goal Sports Park");
        pitch.put("size", "SEVEN_A_SIDE");
        pitch.put("surface", "ARTIFICIAL_TURF");
        pitch.put("capacity", 16);
        pitch.put("hourlyPrice", 40);
        pitch.put("openTime", "08:00");
        pitch.put("closeTime", "23:00");
        pitch.put("facilities", List.of("FLOODLIGHTS", "PARKING"));
        pitch.put("active", true);
        Res created = send("POST", "/api/admin/pitches", admin, pitch);
        assertEquals(201, created.status(), created.raw());
        long pitchId = created.json().path("id").asLong();
        pitch.put("hourlyPrice", 45);
        Res edited = send("PUT", "/api/admin/pitches/" + pitchId, admin, pitch);
        assertEquals(200, edited.status(), edited.raw());
        assertEquals(0, edited.json().path("hourlyPrice").decimalValue().compareTo(new java.math.BigDecimal("45")));
        assertTrue(send("GET", "/api/pitches", null, null).json().toString().contains("Cedar Field"), "visible to customers");

        // Two customers request the new pitch.
        String ahmad = token("ahmad@example.com", "Customer@123");
        String lina = token("lina@example.com", "Player@123");
        Res b1 = send("POST", "/api/bookings", ahmad, Map.of("pitchId", pitchId, "date", DAY, "startTime", "18:00", "durationMinutes", 60));
        Res b2 = send("POST", "/api/bookings", lina, Map.of("pitchId", pitchId, "date", DAY, "startTime", "20:00", "durationMinutes", 60));
        assertEquals(201, b1.status(), b1.raw());
        assertEquals(201, b2.status(), b2.raw());
        long id1 = b1.json().path("id").asLong();
        long id2 = b2.json().path("id").asLong();

        // 4-5. Review pending bookings, confirm one and reject the other.
        Res pending = send("GET", "/api/admin/bookings?status=PENDING&pitchId=" + pitchId, admin, null);
        assertEquals(2, pending.json().path("totalItems").asLong(), pending.raw());
        assertEquals("CONFIRMED", send("POST", "/api/admin/bookings/" + id1 + "/confirm", admin, null).json().path("status").asText());
        Res rejected = send("POST", "/api/admin/bookings/" + id2 + "/reject", admin, Map.of("reason", "Pitch reserved for a league fixture"));
        assertEquals("REJECTED", rejected.json().path("status").asText());
        Res again = send("POST", "/api/admin/bookings/" + id2 + "/confirm", admin, null);
        assertEquals(409, again.status(), "a rejected booking cannot be confirmed");

        // Record the cash payment for the confirmed booking.
        long paymentId = b1.json().path("payment").path("id").asLong();
        Res paid = send("POST", "/api/admin/payments/" + paymentId + "/confirm", admin, Map.of("method", "CASH_AT_FACILITY", "note", "Paid at desk"));
        assertEquals(200, paid.status(), paid.raw());
        assertEquals("PAID", paid.json().path("status").asText());

        // 6. Manage the schedule: block maintenance and see it in the calendar.
        Map<String, Object> block = new LinkedHashMap<>();
        block.put("pitchId", pitchId);
        block.put("type", "MAINTENANCE");
        block.put("start", DAY + "T09:00:00");
        block.put("end", DAY + "T11:00:00");
        block.put("reason", "Line marking");
        block.put("cancelConflicting", false);
        assertEquals(201, send("POST", "/api/admin/blocked-times", admin, block).status());
        Res calendar = send("GET", "/api/admin/schedule?from=" + DAY + "&to=" + DAY + "&pitchId=" + pitchId, admin, null);
        assertEquals(200, calendar.status(), calendar.raw());
        boolean hasBlock = false;
        boolean hasConfirmed = false;
        for (JsonNode e : calendar.json()) {
            hasBlock |= "BLOCK".equals(e.path("kind").asText()) && "MAINTENANCE".equals(e.path("status").asText());
            hasConfirmed |= "BOOKING".equals(e.path("kind").asText()) && e.path("id").asLong() == id1
                    && "CONFIRMED".equals(e.path("status").asText());
        }
        assertTrue(hasBlock && hasConfirmed, "calendar shows the maintenance block and the confirmed booking: " + calendar.raw());
        Res blockedBooking = send("POST", "/api/bookings", lina, Map.of("pitchId", pitchId, "date", DAY, "startTime", "10:00", "durationMinutes", 60));
        assertEquals(409, blockedBooking.status());

        // 7. Reports use the recorded payment.
        Res report = send("GET", "/api/admin/reports?from=" + DAY + "&to=" + DAY, admin, null);
        assertEquals(200, report.status(), report.raw());
        assertEquals(0, report.json().path("totals").path("revenue").decimalValue().compareTo(paid.json().path("amount").decimalValue()));
        Res csv = send("GET", "/api/admin/reports/export.csv?from=" + DAY + "&to=" + DAY, admin, null);
        assertEquals(200, csv.status());
        assertTrue(csv.contentType().startsWith("text/csv"));
        assertTrue(csv.raw().contains(b1.json().path("reference").asText()));

        // Role-based access: a receptionist may view bookings but not manage pitches; a customer sees nothing.
        String reception = token("reception@fpms.local", "Reception@123");
        assertEquals(200, send("GET", "/api/admin/bookings", reception, null).status());
        assertEquals(403, send("POST", "/api/admin/pitches", reception, pitch).status());
        assertEquals(403, send("GET", "/api/admin/dashboard", ahmad, null).status());
        assertEquals(401, send("GET", "/api/admin/dashboard", null, null).status());
    }

    @Test
    void administratorManagesCustomersAndEmployeePermissions() throws Exception {
        String admin = token("admin@fpms.local", "Admin@123");
        String customer = token("ahmad@example.com", "Customer@123");
        Res matches = send("GET", "/api/admin/customers?q=ahmad@example.com", admin, null);
        assertEquals(200, matches.status(), matches.raw());
        assertEquals(1, matches.json().size());
        long customerId = matches.json().get(0).path("id").asLong();
        Res details = send("GET", "/api/admin/customers/" + customerId, admin, null);
        assertEquals(200, details.status());
        assertEquals("CUSTOMER", details.json().path("user").path("role").asText());
        String statusPath = "/api/admin/customers/" + customerId + "/status";
        assertEquals(200, send("PATCH", statusPath, admin, Map.of("enabled", false)).status());
        assertEquals(401, send("GET", "/api/profile", customer, null).status());
        assertEquals(200, send("PATCH", statusPath, admin, Map.of("enabled", true)).status());

        String email = "coordinator@example.com";
        String password = "Coordinator2026";
        Map<String, Object> employee = new LinkedHashMap<>(Map.of("fullName", "Test Coordinator",
                "email", email, "phone", "0790000076", "password", password, "role", "EMPLOYEE",
                "jobTitle", "Coordinator", "permissions", List.of("VIEW_CUSTOMERS")));
        Res created = send("POST", "/api/admin/employees", admin, employee);
        assertEquals(201, created.status(), created.raw());
        String employeePath = "/api/admin/employees/" + created.json().path("id").asLong();
        String staff = token(email, password);
        assertEquals(200, send("GET", "/api/admin/customers", staff, null).status());
        assertEquals(403, send("GET", "/api/admin/bookings", staff, null).status());

        employee.remove("email");
        employee.remove("password");
        employee.put("permissions", List.of("VIEW_BOOKINGS"));
        assertEquals(200, send("PUT", employeePath, admin, employee).status());
        assertEquals(403, send("GET", "/api/admin/customers", staff, null).status());
        assertEquals(200, send("GET", "/api/admin/bookings", staff, null).status());
        assertEquals(200, send("PATCH", employeePath + "/status", admin, Map.of("enabled", false)).status());
        assertEquals(401, send("GET", "/api/admin/bookings", staff, null).status());
    }

    private String token(String email, String password) throws Exception {
        Res r = send("POST", "/api/auth/login", null, Map.of("email", email, "password", password));
        assertEquals(200, r.status(), r.raw());
        return r.json().path("token").asText();
    }

    private Res send(String method, String path, String token, Object body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            b.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
        } else {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        }
        HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        String raw = r.body();
        JsonNode json = raw != null && raw.trim().matches("(?s)^[\\[{].*") ? mapper.readTree(raw) : null;
        return new Res(r.statusCode(), json, raw, r.headers().firstValue("Content-Type").orElse(""));
    }

    private static long idOf(JsonNode pitches, String name) {
        for (JsonNode p : pitches) {
            if (name.equals(p.path("name").asText())) {
                return p.path("id").asLong();
            }
        }
        throw new AssertionError("pitch not found: " + name);
    }

    private static String statusAt(JsonNode availability, String start) {
        for (JsonNode s : availability.path("slots")) {
            if (s.path("start").asText().startsWith(start)) {
                return s.path("status").asText();
            }
        }
        assertNotNull(null, "slot " + start + " not found");
        return null;
    }
}
