package com.fpms.blackbox;

import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-08 Create a reservation - black-box (EP & 2-BVA)")
class Fr08CreateReservationBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-08";

    @Test
    void ep01_validBooking() {
        Res r = book(customer(), "Falcon Arena", "2026-11-10", "18:00", 60);
        bb(FR, EP, "EP-08-01", "Valid class: customer books a free slot",
                "Falcon Arena, 2026-11-10 18:00, 60 min", "HTTP 201 - status PENDING, reference FP-261110-XXXXX",
                r, 201, null, "PENDING".equals(r.text("status")) && r.text("reference").startsWith("FP-261110-"));
    }

    @Test
    void ep02_unauthenticated() {
        bb(FR, EP, "EP-08-02", "Invalid class: not logged in", "No token; Falcon Arena, 2026-11-10 18:00, 60 min",
                "HTTP 401 - UNAUTHORIZED", book(null, "Falcon Arena", "2026-11-10", "18:00", 60), 401, "UNAUTHORIZED");
    }

    @Test
    void ep03_staffCannotBook() {
        bb(FR, EP, "EP-08-03", "Invalid class: staff (non-customer) account", "Admin token; Falcon Arena, 2026-11-10 18:00",
                "HTTP 403 - FORBIDDEN", book(admin(), "Falcon Arena", "2026-11-10", "18:00", 60), 403, "FORBIDDEN");
    }

    @Test
    void ep04_missingStartTime() {
        Map<String, Object> req = booking(pitchId("Falcon Arena"), "2026-11-10", "18:00", 60);
        req.remove("startTime");
        bb(FR, EP, "EP-08-04", "Invalid class: required field missing", "startTime omitted",
                "HTTP 400 - VALIDATION_FAILED (startTime)", post("/api/bookings", customer(), req), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep05_inactivePitch() {
        bb(FR, EP, "EP-08-05", "Invalid class: pitch is inactive", "Training Ground B, 2026-11-10 10:00, 60 min",
                "HTTP 422 - PITCH_INACTIVE", book(customer(), "Training Ground B", "2026-11-10", "10:00", 60), 422, "PITCH_INACTIVE");
    }

    @Test
    void ep06_unknownPitch() {
        bb(FR, EP, "EP-08-06", "Invalid class: pitch does not exist", "pitchId=999",
                "HTTP 404 - NOT_FOUND", post("/api/bookings", customer(), booking(999, "2026-11-10", "10:00", 60)), 404, "NOT_FOUND");
    }

    @Test
    void ep07_misalignedStart() {
        bb(FR, EP, "EP-08-07", "Invalid class: start time not on a 30-minute boundary", "startTime=10:15",
                "HTTP 400 - INVALID_START_TIME", book(customer(), "Falcon Arena", "2026-11-10", "10:15", 60), 400, "INVALID_START_TIME");
    }

    @Test
    void ep08_outsideHours() {
        bb(FR, EP, "EP-08-08", "Invalid class: before the pitch opens", "Eagle Park (opens 09:00), startTime=08:00",
                "HTTP 422 - OUTSIDE_OPERATING_HOURS", book(customer(), "Eagle Park", "2026-11-10", "08:00", 60), 422, "OUTSIDE_OPERATING_HOURS");
    }

    @Test
    void ep09_autoConfirm() {
        put("/api/admin/settings", admin(), Map.of("values", Map.of("booking.auto-confirm", "true")));
        Res r = book(customer(), "Falcon Arena", "2026-11-10", "18:00", 60);
        bb(FR, EP, "EP-08-09", "Valid class: auto-confirm policy enabled", "booking.auto-confirm=true; valid request",
                "HTTP 201 - status CONFIRMED", r, 201, null, "CONFIRMED".equals(r.text("status")));
    }

    @Test
    void ep10_notesTooLong() {
        Map<String, Object> req = booking(pitchId("Falcon Arena"), "2026-11-10", "18:00", 60);
        req.put("notes", repeat('n', 501));
        bb(FR, EP, "EP-08-10", "Invalid class: notes longer than 500 characters", "notes=501 chars",
                "HTTP 400 - VALIDATION_FAILED (notes)", post("/api/bookings", customer(), req), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep11_durationNotStep() {
        bb(FR, EP, "EP-08-11", "Invalid class: duration not a multiple of 30", "duration=75",
                "HTTP 400 - INVALID_DURATION", book(customer(), "Falcon Arena", "2026-11-10", "10:00", 75), 400, "INVALID_DURATION");
    }

    @Test
    void bva01_duration30() {
        bb(FR, BVA, "BVA-08-01", "Duration = 30 (min 60 - one step)", "duration=30",
                "HTTP 400 - INVALID_DURATION", book(customer(), "Falcon Arena", "2026-11-10", "10:00", 30), 400, "INVALID_DURATION");
    }

    @Test
    void bva02_duration60() {
        bb(FR, BVA, "BVA-08-02", "Duration = 60 (min)", "duration=60",
                "HTTP 201 - booking created", book(customer(), "Falcon Arena", "2026-11-10", "10:00", 60), 201, null);
    }

    @Test
    void bva03_duration180() {
        bb(FR, BVA, "BVA-08-03", "Duration = 180 (max)", "duration=180",
                "HTTP 201 - booking created", book(customer(), "Falcon Arena", "2026-11-10", "10:00", 180), 201, null);
    }

    @Test
    void bva04_duration210() {
        bb(FR, BVA, "BVA-08-04", "Duration = 210 (max + one step)", "duration=210",
                "HTTP 400 - INVALID_DURATION", book(customer(), "Falcon Arena", "2026-11-10", "10:00", 210), 400, "INVALID_DURATION");
    }

    @Test
    void bva05_leadTimeTooShort() {
        bb(FR, BVA, "BVA-08-05", "Start = now (lead time 0 < 30 min)", "date=2026-11-09, startTime=08:00 (now 08:00)",
                "HTTP 422 - BOOKING_IN_PAST", book(customer(), "Falcon Arena", "2026-11-09", "08:00", 60), 422, "BOOKING_IN_PAST");
    }

    @Test
    void bva06_leadTimeExact() {
        bb(FR, BVA, "BVA-08-06", "Start = now + 30 min (minimum lead time)", "date=2026-11-09, startTime=08:30",
                "HTTP 201 - booking created", book(customer(), "Falcon Arena", "2026-11-09", "08:30", 60), 201, null);
    }

    @Test
    void bva07_horizonLastDay() {
        bb(FR, BVA, "BVA-08-07", "Date = today + 30 days (max advance)", "date=2026-12-09",
                "HTTP 201 - booking created", book(customer(), "Falcon Arena", "2026-12-09", "10:00", 60), 201, null);
    }

    @Test
    void bva08_beyondHorizon() {
        bb(FR, BVA, "BVA-08-08", "Date = today + 31 days (max advance + 1)", "date=2026-12-10",
                "HTTP 422 - BEYOND_HORIZON", book(customer(), "Falcon Arena", "2026-12-10", "10:00", 60), 422, "BEYOND_HORIZON");
    }

    @Test
    void bva09_endsAtClosing() {
        bb(FR, BVA, "BVA-08-09", "End time = closing time 23:00", "startTime=22:00, duration=60",
                "HTTP 201 - booking created", book(customer(), "Falcon Arena", "2026-11-10", "22:00", 60), 201, null);
    }

    @Test
    void bva10_endsAfterClosing() {
        bb(FR, BVA, "BVA-08-10", "End time = closing time + 30 min", "startTime=22:30, duration=60",
                "HTTP 422 - OUTSIDE_OPERATING_HOURS", book(customer(), "Falcon Arena", "2026-11-10", "22:30", 60), 422, "OUTSIDE_OPERATING_HOURS");
    }
}
