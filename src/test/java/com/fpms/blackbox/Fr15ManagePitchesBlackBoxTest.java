package com.fpms.blackbox;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.fpms.support.Evidence.Kind.BVA;
import static com.fpms.support.Evidence.Kind.EP;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

@DisplayName("FR-15 Manage pitches - black-box (EP & 2-BVA)")
class Fr15ManagePitchesBlackBoxTest extends ApiTestSupport {

    private static final String FR = "FR-15";

    private Map<String, Object> pitch(String name, String size, Integer capacity, String price, String open, String close) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("description", "A brand new practice pitch for testing.");
        m.put("location", "Test Wing");
        m.put("size", size);
        m.put("surface", "ARTIFICIAL_TURF");
        m.put("capacity", capacity);
        m.put("hourlyPrice", price);
        m.put("openTime", open);
        m.put("closeTime", close);
        m.put("facilities", List.of("PARKING", "FLOODLIGHTS"));
        m.put("active", true);
        return m;
    }

    private Res create(Map<String, Object> body) {
        return post("/api/admin/pitches", admin(), body);
    }

    private Res createDefault(String name, Integer capacity, String price, String open, String close) {
        return create(pitch(name, "FIVE_A_SIDE", capacity, price, open, close));
    }

    private Res upload(String filename, String contentType, byte[] content) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", filename, contentType, content);
        MvcResult r = mvc.perform(multipart("/api/admin/pitches/" + pitchId("Falcon Arena") + "/images")
                .file(file).param("caption", "Test image").header("Authorization", "Bearer " + admin())).andReturn();
        String raw = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return new Res(r.getResponse().getStatus(), raw.isBlank() ? null : mapper.readTree(raw), raw);
    }

    @Test
    void ep01_createValid() {
        bb(FR, EP, "EP-15-01", "Valid class: all pitch fields valid",
                "name=Practice Cage, 5-a-side, capacity 12, 30.00/h, 09:00-21:00", "HTTP 201 - pitch created",
                createDefault("Practice Cage", 12, "30.00", "09:00", "21:00"), 201, null);
    }

    @Test
    void ep02_duplicateName() {
        bb(FR, EP, "EP-15-02", "Invalid class: name already used", "name=falcon arena (case-insensitive duplicate)",
                "HTTP 400 - VALIDATION_FAILED (name)", createDefault("falcon arena", 12, "30.00", "09:00", "21:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep03_missingSize() {
        bb(FR, EP, "EP-15-03", "Invalid class: size missing", "size=null",
                "HTTP 400 - VALIDATION_FAILED (size)", create(pitch("Practice Cage", null, 12, "30.00", "09:00", "21:00")), 400, "VALIDATION_FAILED");
    }

    @Test
    void ep04_updatePrice() {
        Map<String, Object> body = pitch("Falcon Arena", "FIVE_A_SIDE", 12, "27.50", "08:00", "23:00");
        Res r = put("/api/admin/pitches/" + pitchId("Falcon Arena"), admin(), body);
        bb(FR, EP, "EP-15-04", "Valid class: update hourly price", "Falcon Arena hourlyPrice 25.00 -> 27.50",
                "HTTP 200 - hourlyPrice=27.50", r, 200, null, "27.5".equals(r.body().path("hourlyPrice").asText())
                        || "27.50".equals(r.body().path("hourlyPrice").asText()));
    }

    @Test
    void ep05_deactivate() {
        Res r = patch("/api/admin/pitches/" + pitchId("Royal Stadium") + "/status", admin(), Map.of("enabled", false));
        bb(FR, EP, "EP-15-05", "Valid class: deactivate a pitch", "PATCH status enabled=false (Royal Stadium)",
                "HTTP 200 - active=false; booking it is refused", r, 200, null,
                !r.body().path("active").asBoolean()
                        && book(customer(), "Royal Stadium", "2026-11-12", "10:00", 60).status() == 422);
    }

    @Test
    void ep06_deleteUnused() {
        long id = createDefault("Temporary Pitch", 12, "30.00", "09:00", "21:00").body().path("id").asLong();
        bb(FR, EP, "EP-15-06", "Valid class: delete a pitch without bookings", "DELETE new pitch",
                "HTTP 204 - deleted", delete("/api/admin/pitches/" + id, admin()), 204, null);
    }

    @Test
    void ep07_deleteWithUpcoming() {
        bookAsCustomer("Falcon Arena", "2026-11-12", "18:00", 60);
        bb(FR, EP, "EP-15-07", "Invalid class: pitch has upcoming bookings", "DELETE Falcon Arena (booking 2026-11-12)",
                "HTTP 409 - PITCH_HAS_UPCOMING_BOOKINGS", delete("/api/admin/pitches/" + pitchId("Falcon Arena"), admin()),
                409, "PITCH_HAS_UPCOMING_BOOKINGS");
    }

    @Test
    void ep08_deleteWithHistory() {
        insertBooking(CUSTOMER, "Olive Grove Pitch", LocalDateTime.of(2026, 11, 1, 10, 0), 60,
                BookingStatus.COMPLETED, PaymentStatus.PAID);
        bb(FR, EP, "EP-15-08", "Invalid class: pitch has booking history only", "DELETE Olive Grove Pitch (completed booking)",
                "HTTP 409 - PITCH_HAS_HISTORY", delete("/api/admin/pitches/" + pitchId("Olive Grove Pitch"), admin()),
                409, "PITCH_HAS_HISTORY");
    }

    @Test
    void ep09_uploadPng() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        bb(FR, EP, "EP-15-09", "Valid class: upload PNG image", "file=pitch.png (PNG signature)",
                "HTTP 201 - image stored under /uploads/", upload("pitch.png", "image/png", png), 201, null);
    }

    @Test
    void ep10_uploadText() throws Exception {
        bb(FR, EP, "EP-15-10", "Invalid class: upload a non-image file", "file=notes.txt (text/plain)",
                "HTTP 400 - UNSUPPORTED_FILE_TYPE", upload("notes.txt", "text/plain", "hello".getBytes()), 400, "UNSUPPORTED_FILE_TYPE");
    }

    @Test
    void ep11_spoofedImage() throws Exception {
        bb(FR, EP, "EP-15-11", "Invalid class: text content declared as image/png", "file=fake.png with text bytes",
                "HTTP 400 - UNSUPPORTED_FILE_TYPE", upload("fake.png", "image/png", "not an image".getBytes()), 400, "UNSUPPORTED_FILE_TYPE");
    }

    @Test
    void ep12_closeBeforeOpen() {
        bb(FR, EP, "EP-15-12", "Invalid class: closing time before opening time", "open=20:00, close=09:00",
                "HTTP 400 - VALIDATION_FAILED (closeTime)", createDefault("Practice Cage", 12, "30.00", "20:00", "09:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva01_price999() {
        bb(FR, BVA, "BVA-15-01", "Hourly price = 9.99 (min - 0.01)", "hourlyPrice=9.99",
                "HTTP 400 - VALIDATION_FAILED", createDefault("Price Low", 12, "9.99", "09:00", "21:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva02_price1000() {
        bb(FR, BVA, "BVA-15-02", "Hourly price = 10.00 (min)", "hourlyPrice=10.00",
                "HTTP 201 - created", createDefault("Price Min", 12, "10.00", "09:00", "21:00"), 201, null);
    }

    @Test
    void bva03_priceMax() {
        bb(FR, BVA, "BVA-15-03", "Hourly price = 1000.00 (max)", "hourlyPrice=1000.00",
                "HTTP 201 - created", createDefault("Price Max", 12, "1000.00", "09:00", "21:00"), 201, null);
    }

    @Test
    void bva04_priceAboveMax() {
        bb(FR, BVA, "BVA-15-04", "Hourly price = 1000.01 (max + 0.01)", "hourlyPrice=1000.01",
                "HTTP 400 - VALIDATION_FAILED", createDefault("Price High", 12, "1000.01", "09:00", "21:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva05_capacity9() {
        bb(FR, BVA, "BVA-15-05", "Capacity = 9 for 5-a-side (min 10 - 1)", "capacity=9",
                "HTTP 400 - VALIDATION_FAILED", createDefault("Cap Low", 9, "30.00", "09:00", "21:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva06_capacity10() {
        bb(FR, BVA, "BVA-15-06", "Capacity = 10 for 5-a-side (min)", "capacity=10",
                "HTTP 201 - created", createDefault("Cap Min", 10, "30.00", "09:00", "21:00"), 201, null);
    }

    @Test
    void bva07_capacity30() {
        bb(FR, BVA, "BVA-15-07", "Capacity = 30 (max)", "capacity=30",
                "HTTP 201 - created", createDefault("Cap Max", 30, "30.00", "09:00", "21:00"), 201, null);
    }

    @Test
    void bva08_capacity31() {
        bb(FR, BVA, "BVA-15-08", "Capacity = 31 (max + 1)", "capacity=31",
                "HTTP 400 - VALIDATION_FAILED", createDefault("Cap High", 31, "30.00", "09:00", "21:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva09_name2() {
        bb(FR, BVA, "BVA-15-09", "Name length = 2 (min - 1)", "name=AB",
                "HTTP 400 - VALIDATION_FAILED", createDefault("AB", 12, "30.00", "09:00", "21:00"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva10_name3() {
        bb(FR, BVA, "BVA-15-10", "Name length = 3 (min)", "name=ABC",
                "HTTP 201 - created", createDefault("ABC", 12, "30.00", "09:00", "21:00"), 201, null);
    }

    @Test
    void bva11_open30Minutes() {
        bb(FR, BVA, "BVA-15-11", "Opening period = 30 min (min 60 - 30)", "open=09:00, close=09:30",
                "HTTP 400 - VALIDATION_FAILED", createDefault("Short Hours", 12, "30.00", "09:00", "09:30"), 400, "VALIDATION_FAILED");
    }

    @Test
    void bva12_open60Minutes() {
        bb(FR, BVA, "BVA-15-12", "Opening period = 60 min (min)", "open=09:00, close=10:00",
                "HTTP 201 - created", createDefault("One Hour", 12, "30.00", "09:00", "10:00"), 201, null);
    }
}
