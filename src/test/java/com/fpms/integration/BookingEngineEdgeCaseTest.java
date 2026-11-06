package com.fpms.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fpms.domain.BookingStatus;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Booking-engine edge cases against one existing booking (Falcon Arena, Tue 2026-11-10 18:00-19:30),
 * plus availability restoration, staff rescheduling and concurrent requests for different overlapping windows.
 */
@DisplayName("Booking engine - overlap matrix, availability restoration and concurrency")
class BookingEngineEdgeCaseTest extends ApiTestSupport {

    private static final String DAY = "2026-11-10";
    private static final String PITCH = "Falcon Arena";

    private String existing() {
        String ref = bookAsCustomer(PITCH, DAY, "18:00", 90);
        assertEquals(200, post("/api/admin/bookings/" + bookingId(ref) + "/confirm", admin(), null).status());
        return ref;
    }

    @ParameterizedTest(name = "{0}: {1} for {2} min -> HTTP {3}")
    @CsvSource(delimiter = '|', value = {
            "same start and same end          | 18:00 |  90 | 409",
            "same start, shorter              | 18:00 |  60 | 409",
            "same start, longer               | 18:00 | 120 | 409",
            "entirely inside the existing one | 18:30 |  60 | 409",
            "partial overlap at the start     | 17:30 |  60 | 409",
            "partial overlap at the end       | 19:00 |  60 | 409",
            "fully encloses the existing one  | 17:00 | 180 | 409",
            "adjacent before (ends 18:00)     | 17:00 |  60 | 201",
            "adjacent after (starts 19:30)    | 19:30 |  60 | 201"
    })
    void overlapMatrix(String label, String start, int minutes, int expectedStatus) {
        existing();
        Res r = book(login(CUSTOMER2, PLAYER_PW), PITCH, DAY, start, minutes);
        assertEquals(expectedStatus, r.status(), label + ": " + r.raw());
        if (expectedStatus == 409) {
            assertEquals("SLOT_UNAVAILABLE", r.code());
        }
    }

    @Test
    void cancellationRestoresTheSlotsInTheAvailabilityGrid() {
        String ref = existing();
        long pitch = pitchId(PITCH);
        assertEquals(List.of("BOOKED", "BOOKED", "BOOKED"), slotStatuses(pitch, "18:00", "18:30", "19:00"));

        assertEquals(200, post("/api/bookings/" + ref + "/cancel", customer(), Map.of("reason", "Team unavailable")).status());

        assertEquals(List.of("AVAILABLE", "AVAILABLE", "AVAILABLE"), slotStatuses(pitch, "18:00", "18:30", "19:00"));
        assertEquals(201, book(login(CUSTOMER2, PLAYER_PW), PITCH, DAY, "18:30", 60).status());
    }

    @Test
    void staffCannotRescheduleIntoAnOccupiedSlot() {
        existing();
        String other = bookAsCustomer(PITCH, DAY, "20:00", 60);
        Res moved = post("/api/admin/bookings/" + bookingId(other) + "/reschedule", admin(),
                Map.of("date", DAY, "startTime", "19:00", "durationMinutes", 60));
        assertEquals(409, moved.status(), moved.raw());
        assertEquals("SLOT_UNAVAILABLE", moved.code());

        Res free = post("/api/admin/bookings/" + bookingId(other) + "/reschedule", admin(),
                Map.of("date", DAY, "startTime", "19:30", "durationMinutes", 60));
        assertEquals(200, free.status(), free.raw());
    }

    @Test
    void concurrentRequestsForDifferentOverlappingWindowsAdmitExactlyOne() throws Exception {
        // Every window contains 20:00-20:30, so at most one of them may succeed.
        String[][] windows = {{"19:00", "120"}, {"19:30", "60"}, {"20:00", "60"}, {"20:00", "90"},
                {"19:30", "90"}, {"18:30", "120"}};
        List<String> emails = List.of("lina@example.com", "omar@example.com", "sara@example.com",
                "yousef@example.com", "maya@example.com", "khaled@example.com");
        List<String> tokens = new ArrayList<>();
        for (String e : emails) {
            tokens.add(login(e, PLAYER_PW));
        }
        long pitch = pitchId("Royal Stadium");
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(windows.length);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < windows.length; i++) {
            String token = tokens.get(i);
            String[] w = windows[i];
            Callable<Integer> task = () -> {
                go.await();
                return post("/api/bookings", token, booking(pitch, DAY, w[0], Integer.parseInt(w[1]))).status();
            };
            results.add(pool.submit(task));
        }
        go.countDown();
        int created = 0;
        int conflicts = 0;
        for (Future<Integer> f : results) {
            int s = f.get();
            if (s == 201) {
                created++;
            } else if (s == 409) {
                conflicts++;
            }
        }
        pool.shutdown();
        assertEquals(1, created, "exactly one overlapping request may succeed");
        assertEquals(windows.length - 1, conflicts);
        long stored = bookingRepository.findAll().stream()
                .filter(b -> b.getPitch().getId() == pitch && BookingStatus.OCCUPYING.contains(b.getStatus()))
                .count();
        assertEquals(1, stored, "exactly one active booking is stored");
    }

    @Test
    void bookingOnADayTheFacilityIsClosedIsRefused() {
        Res hours = get("/api/admin/working-hours", admin());
        List<Map<String, Object>> days = new ArrayList<>();
        for (JsonNode d : hours.body()) {
            Map<String, Object> m = mapper.convertValue(d, Map.class);
            if ("TUESDAY".equals(d.path("day").asText())) {
                m.put("open", false);
            }
            days.add(m);
        }
        Res saved = put("/api/admin/working-hours", admin(), days);
        assertEquals(200, saved.status(), saved.raw());

        Res r = book(customer(), PITCH, DAY, "18:00", 60);
        assertEquals(422, r.status(), r.raw());
        assertEquals("FACILITY_CLOSED", r.code());
        assertFalse(slotsFor(pitchId(PITCH)).path("open").asBoolean(true), "availability reports the day as closed");
        boolean tuesdayClosedInPublicInfo = false;
        for (JsonNode d : get("/api/public/info", null).body().path("workingHours")) {
            tuesdayClosedInPublicInfo |= "TUESDAY".equals(d.path("day").asText()) && !d.path("open").asBoolean();
        }
        assertTrue(tuesdayClosedInPublicInfo, "public facility information shows the changed working hours");
    }

    private JsonNode slotsFor(long pitch) {
        Res r = get("/api/pitches/" + pitch + "/availability?date=" + DAY, null);
        assertEquals(200, r.status(), r.raw());
        return r.body();
    }

    private List<String> slotStatuses(long pitch, String... starts) {
        JsonNode body = slotsFor(pitch);
        List<String> out = new ArrayList<>();
        for (String s : starts) {
            for (JsonNode slot : body.path("slots")) {
                if (slot.path("start").asText().startsWith(s)) {
                    out.add(slot.path("status").asText());
                }
            }
        }
        return out;
    }
}
