package com.fpms.blackbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.StreamSupport;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;

@DisplayName("FR-13 Notifications - black-box (EP & 2-BVA)")
class Fr13NotificationsBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-13";

    private static boolean hasType(JsonNode list, String type) {
        return StreamSupport.stream(list.spliterator(), false).anyMatch(n -> type.equals(n.path("type").asText()));
    }

    private Res announce(String title, String message) {
        return post("/api/admin/announcements", admin(), Map.of("title", title, "message", message));
    }

    @Test
    void ep01_list() {
        Res r = get("/api/notifications", customer());
        bb(FR, EP, "EP-13-01", "Valid class: customer lists notifications",
                "GET /api/notifications (2 seeded: welcome + announcement)", "HTTP 200 - 2 notifications", r, 200, null,
                r.body().size() == 2);
    }

    @Test
    void ep02_bookingCreatedNotification() {
        bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        Res r = get("/api/notifications", customer());
        bb(FR, EP, "EP-13-02", "Valid class: booking created", "Create booking, then list notifications",
                "HTTP 200 - list contains BOOKING_CREATED", r, 200, null, hasType(r.body(), "BOOKING_CREATED"));
    }

    @Test
    void ep03_confirmedNotification() {
        String ref = bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        post("/api/admin/bookings/" + bookingId(ref) + "/confirm", admin(), null);
        Res r = get("/api/notifications", customer());
        bb(FR, EP, "EP-13-03", "Valid class: booking confirmed by staff", "Admin confirms booking, customer lists notifications",
                "HTTP 200 - list contains BOOKING_CONFIRMED", r, 200, null, hasType(r.body(), "BOOKING_CONFIRMED"));
    }

    @Test
    void ep04_markOwnRead() {
        String token = customer();
        long id = get("/api/notifications", token).body().get(0).path("id").asLong();
        Res r = post("/api/notifications/" + id + "/read", token, null);
        bb(FR, EP, "EP-13-04", "Valid class: mark own notification as read", "POST /api/notifications/{own id}/read",
                "HTTP 200 - read=true", r, 200, null, r.body().path("read").asBoolean());
    }

    @Test
    void ep05_markOthersRead() {
        long id = get("/api/notifications", customer()).body().get(0).path("id").asLong();
        bb(FR, EP, "EP-13-05", "Invalid class: notification belongs to another user", "Lina marks Ahmad's notification",
                "HTTP 404 - NOT_FOUND", post("/api/notifications/" + id + "/read", login(CUSTOMER2, PLAYER_PW), null), 404, "NOT_FOUND");
    }

    @Test
    void ep06_markAllRead() {
        String token = customer();
        bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        Res r = post("/api/notifications/read-all", token, null);
        Res count = get("/api/notifications/unread-count", token);
        bb(FR, EP, "EP-13-06", "Valid class: mark all as read", "2 unread (announcement + booking), POST read-all",
                "HTTP 200 - updated=2, unread count becomes 0", r, 200, null,
                r.body().path("updated").asInt() == 2 && count.body().path("count").asInt() == 0);
    }

    @Test
    void ep07_announcement() {
        Res r = announce("Pitch upgrade", "Falcon Arena gets new turf next week.");
        bb(FR, EP, "EP-13-07", "Valid class: admin sends an announcement", "title=Pitch upgrade, message=37 chars",
                "HTTP 200 - recipients=8 (all active customers)", r, 200, null, r.body().path("recipients").asInt() == 8);
    }

    @Test
    void ep08_employeeCannotAnnounce() {
        bb(FR, EP, "EP-13-08", "Invalid class: employee without admin role", "staff@fpms.local sends announcement",
                "HTTP 403 - FORBIDDEN", post("/api/admin/announcements", login(STAFF, STAFF_PW),
                        Map.of("title", "Hello", "message", "Message body")), 403, "FORBIDDEN");
    }

    @Test
    void ep09_unauthenticated() {
        bb(FR, EP, "EP-13-09", "Invalid class: not logged in", "GET /api/notifications without token",
                "HTTP 401 - UNAUTHORIZED", get("/api/notifications", null), 401, "UNAUTHORIZED");
    }

    @Test
    void bva01_title2() {
        bb(FR, BVA, "BVA-13-01", "Announcement title length = 2 (min - 1)", "title=Hi",
                "HTTP 400 - VALIDATION_FAILED (title)", announce("Hi", "Valid message"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva02_title3() {
        bb(FR, BVA, "BVA-13-02", "Announcement title length = 3 (min)", "title=Hey",
                "HTTP 200 - sent", announce("Hey", "Valid message"), 200, null);
    }

    @Test
    void bva03_title150() {
        bb(FR, BVA, "BVA-13-03", "Announcement title length = 150 (max)", "title=150 chars",
                "HTTP 200 - sent", announce(repeat('t', 150), "Valid message"), 200, null);
    }

    @Test
    void bva04_title151() {
        bb(FR, BVA, "BVA-13-04", "Announcement title length = 151 (max + 1)", "title=151 chars",
                "HTTP 400 - VALIDATION_FAILED (title)", announce(repeat('t', 151), "Valid message"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva05_message4() {
        bb(FR, BVA, "BVA-13-05", "Announcement message length = 4 (min - 1)", "message=abcd",
                "HTTP 400 - VALIDATION_FAILED (message)", announce("Notice", "abcd"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva06_message5() {
        bb(FR, BVA, "BVA-13-06", "Announcement message length = 5 (min)", "message=abcde",
                "HTTP 200 - sent", announce("Notice", "abcde"), 200, null);
    }

    @Test
    void bva07_message1000() {
        bb(FR, BVA, "BVA-13-07", "Announcement message length = 1000 (max)", "message=1000 chars",
                "HTTP 200 - sent", announce("Notice", repeat('m', 1000)), 200, null);
    }

    @Test
    void bva08_message1001() {
        bb(FR, BVA, "BVA-13-08", "Announcement message length = 1001 (max + 1)", "message=1001 chars",
                "HTTP 400 - VALIDATION_FAILED (message)", announce("Notice", repeat('m', 1001)), 400, "VALIDATION_FAILED");
    }
}
