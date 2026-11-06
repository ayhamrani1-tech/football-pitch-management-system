package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-10 Prevent overlapping bookings - black-box (EP & 2-BVA)")
class Fr10PreventOverlapBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-10";
    private static final String DAY = "2026-11-10";

    /** Existing confirmed booking on Falcon Arena, Tuesday 18:00-19:00. */
    private String existing() {
        String ref = bookAsCustomer("Falcon Arena", DAY, "18:00", 60);
        post("/api/admin/bookings/" + bookingId(ref) + "/confirm", admin(), null);
        return ref;
    }

    private Res other(String pitch, String time, int duration) {
        return book(login(CUSTOMER2, PLAYER_PW), pitch, DAY, time, duration);
    }

    @Test
    void ep01_exactSameSlot() {
        existing();
        bb(FR, EP, "EP-10-01", "Invalid class: identical slot already booked",
                "Existing 18:00-19:00; new Falcon Arena 18:00, 60 min", "HTTP 409 - SLOT_UNAVAILABLE",
                other("Falcon Arena", "18:00", 60), 409, "SLOT_UNAVAILABLE");
    }

    @Test
    void ep02_startsInside() {
        existing();
        bb(FR, EP, "EP-10-02", "Invalid class: new booking starts inside an existing one",
                "Existing 18:00-19:00; new 18:30, 90 min", "HTTP 409 - SLOT_UNAVAILABLE",
                other("Falcon Arena", "18:30", 90), 409, "SLOT_UNAVAILABLE");
    }

    @Test
    void ep03_encloses() {
        existing();
        bb(FR, EP, "EP-10-03", "Invalid class: new booking fully encloses an existing one",
                "Existing 18:00-19:00; new 17:30, 120 min", "HTTP 409 - SLOT_UNAVAILABLE",
                other("Falcon Arena", "17:30", 120), 409, "SLOT_UNAVAILABLE");
    }

    @Test
    void ep04_otherPitch() {
        existing();
        bb(FR, EP, "EP-10-04", "Valid class: same time on a different pitch",
                "Existing Falcon 18:00-19:00; new Night Owl Dome 18:00, 60 min", "HTTP 201 - booking created",
                other("Night Owl Dome", "18:00", 60), 201, null);
    }

    @Test
    void ep05_cancelledFreesSlot() {
        String ref = bookAsCustomer("Falcon Arena", DAY, "18:00", 60);
        post("/api/bookings/" + ref + "/cancel", customer(), Map.of("reason", "Plans changed"));
        bb(FR, EP, "EP-10-05", "Valid class: overlapping booking was cancelled",
                "Cancelled booking 18:00-19:00; new 18:00, 60 min", "HTTP 201 - booking created",
                other("Falcon Arena", "18:00", 60), 201, null);
    }

    @Test
    void ep06_maintenanceBlock() {
        bb(FR, EP, "EP-10-06", "Invalid class: overlaps a maintenance period",
                "Eagle Park maintenance 2026-11-12 09:00-13:00; new 10:00, 60 min", "HTTP 409 - SLOT_BLOCKED",
                book(customer(), "Eagle Park", "2026-11-12", "10:00", 60), 409, "SLOT_BLOCKED");
    }

    @Test
    void ep07_rejectedFreesSlot() {
        String ref = bookAsCustomer("Falcon Arena", DAY, "18:00", 60);
        post("/api/admin/bookings/" + bookingId(ref) + "/reject", admin(), Map.of("reason", "League fixture"));
        bb(FR, EP, "EP-10-07", "Valid class: overlapping booking was rejected",
                "Rejected booking 18:00-19:00; new 18:00, 60 min", "HTTP 201 - booking created",
                other("Falcon Arena", "18:00", 60), 201, null);
    }

    @Test
    void ep08_concurrentRequests() throws Exception {
        List<String> emails = List.of("lina@example.com", "omar@example.com", "sara@example.com", "yousef@example.com",
                "maya@example.com", "khaled@example.com", "noor@example.com");
        List<String> tokens = new ArrayList<>();
        tokens.add(customer());
        for (String e : emails) {
            tokens.add(login(e, PLAYER_PW));
        }
        long pitch = pitchId("Royal Stadium");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(tokens.size());
        List<Future<Integer>> results = new ArrayList<>();
        for (String t : tokens) {
            Callable<Integer> task = () -> {
                start.await();
                return post("/api/bookings", t, booking(pitch, DAY, "20:00", 60)).status();
            };
            results.add(pool.submit(task));
        }
        start.countDown();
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
        long stored = bookingRepository.findAll().stream().filter(b -> b.getPitch().getId() == pitch).count();
        Res summary = new Res(created == 1 ? 201 : 500, null, created + " created, " + conflicts + " conflicts");
        bb(FR, EP, "EP-10-08", "Invalid class: 8 customers request the same slot simultaneously",
                "8 parallel POST /api/bookings, Royal Stadium 2026-11-10 20:00, 60 min",
                "Exactly 1 booking created (HTTP 201), 7 rejected (HTTP 409); 1 row stored",
                summary, 201, null, conflicts == 7 && stored == 1);
    }

    @Test
    void ep09_quoteForTakenSlot() {
        existing();
        Res r = get("/api/pitches/" + pitchId("Falcon Arena") + "/quote?date=" + DAY + "&startTime=18:00&duration=60", null);
        bb(FR, EP, "EP-10-09", "Invalid class: price quote requested for an occupied slot",
                "GET quote Falcon Arena 2026-11-10 18:00, 60 min (taken)", "HTTP 200 - available=false with conflict message",
                r, 200, null, "false".equals(r.text("available")));
    }

    @Test
    void bva01_endsAtExistingStart() {
        existing();
        bb(FR, BVA, "BVA-10-01", "New end = existing start (touching, no overlap)",
                "Existing 18:00-19:00; new 17:00-18:00", "HTTP 201 - booking created",
                other("Falcon Arena", "17:00", 60), 201, null);
    }

    @Test
    void bva02_overlapsStartBy30() {
        existing();
        bb(FR, BVA, "BVA-10-02", "New end = existing start + 30 min (overlap 30 min)",
                "Existing 18:00-19:00; new 17:30-18:30", "HTTP 409 - SLOT_UNAVAILABLE",
                other("Falcon Arena", "17:30", 60), 409, "SLOT_UNAVAILABLE");
    }

    @Test
    void bva03_startsAtExistingEnd() {
        existing();
        bb(FR, BVA, "BVA-10-03", "New start = existing end (touching, no overlap)",
                "Existing 18:00-19:00; new 19:00-20:00", "HTTP 201 - booking created",
                other("Falcon Arena", "19:00", 60), 201, null);
    }

    @Test
    void bva04_overlapsEndBy30() {
        existing();
        bb(FR, BVA, "BVA-10-04", "New start = existing end - 30 min (overlap 30 min)",
                "Existing 18:00-19:00; new 18:30-19:30", "HTTP 409 - SLOT_UNAVAILABLE",
                other("Falcon Arena", "18:30", 60), 409, "SLOT_UNAVAILABLE");
    }

    @Test
    void bva05_afterMaintenance() {
        bb(FR, BVA, "BVA-10-05", "New start = maintenance end (13:00)",
                "Eagle Park maintenance 09:00-13:00; new 13:00-14:00", "HTTP 201 - booking created",
                book(customer(), "Eagle Park", "2026-11-12", "13:00", 60), 201, null);
    }

    @Test
    void bva06_overlapsMaintenanceEnd() {
        bb(FR, BVA, "BVA-10-06", "New start = maintenance end - 30 min",
                "Eagle Park maintenance 09:00-13:00; new 12:30-13:30", "HTTP 409 - SLOT_BLOCKED",
                book(customer(), "Eagle Park", "2026-11-12", "12:30", 60), 409, "SLOT_BLOCKED");
    }
}
