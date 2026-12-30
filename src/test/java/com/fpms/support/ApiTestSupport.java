package com.fpms.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fpms.config.DemoDataSeeder;
import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentMethod;
import com.fpms.domain.PaymentStatus;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PaymentRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Base class for API-level (black-box) tests. Every test starts from the same seeded database:
 * fixed clock Monday 2026-11-09 08:00, demo staff/customers, six pitches, three pricing rules
 * and one maintenance block (Eagle Park, Thu 2026-11-12 09:00-13:00), and no bookings.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    public static final String ADMIN = DemoDataSeeder.ADMIN_EMAIL;
    public static final String ADMIN_PW = DemoDataSeeder.ADMIN_PASSWORD;
    public static final String STAFF = DemoDataSeeder.STAFF_EMAIL;
    public static final String STAFF_PW = DemoDataSeeder.STAFF_PASSWORD;
    public static final String RECEPTION = DemoDataSeeder.RECEPTION_EMAIL;
    public static final String RECEPTION_PW = DemoDataSeeder.RECEPTION_PASSWORD;
    public static final String CUSTOMER = DemoDataSeeder.CUSTOMER_EMAIL;
    public static final String CUSTOMER_PW = DemoDataSeeder.CUSTOMER_PASSWORD;
    public static final String CUSTOMER2 = "lina@example.com";
    public static final String PLAYER_PW = "Player@123";

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper mapper;
    @Autowired
    protected TestDataResetter resetter;
    @Autowired
    protected PitchRepository pitchRepository;

    @BeforeEach
    void resetDatabase() {
        resetter.reset();
    }

    /** A captured HTTP response. */
    public record Res(int status, JsonNode body, String raw) {
        public String text(String field) {
            JsonNode n = body == null ? null : body.get(field);
            return n == null || n.isNull() ? null : n.asText();
        }

        public String code() {
            return text("code");
        }

        public String message() {
            return text("message");
        }
    }

    protected Res call(HttpMethod method, String path, String token, Object body) {
        try {
            MockHttpServletRequestBuilder req = request(method, path);
            if (token != null) {
                req.header("Authorization", "Bearer " + token);
            }
            if (body != null) {
                req.contentType(MediaType.APPLICATION_JSON)
                        .content(body instanceof String s ? s : mapper.writeValueAsString(body));
            }
            MvcResult r = mvc.perform(req).andReturn();
            String raw = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
            JsonNode json = null;
            if (r.getResponse().getContentType() != null
                    && r.getResponse().getContentType().startsWith(MediaType.APPLICATION_JSON_VALUE) && !raw.isBlank()) {
                json = mapper.readTree(raw);
            }
            return new Res(r.getResponse().getStatus(), json, raw);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    protected Res get(String path, String token) {
        return call(HttpMethod.GET, path, token, null);
    }

    protected Res post(String path, String token, Object body) {
        return call(HttpMethod.POST, path, token, body);
    }

    protected Res put(String path, String token, Object body) {
        return call(HttpMethod.PUT, path, token, body);
    }

    protected Res patch(String path, String token, Object body) {
        return call(HttpMethod.PATCH, path, token, body);
    }

    protected Res delete(String path, String token) {
        return call(HttpMethod.DELETE, path, token, null);
    }

    protected String login(String email, String password) {
        Res r = post("/api/auth/login", null, Map.of("email", email, "password", password));
        if (r.status() != 200) {
            throw new IllegalStateException("Login failed for " + email + ": " + r.raw());
        }
        return r.text("token");
    }

    protected String admin() {
        return login(ADMIN, ADMIN_PW);
    }

    protected String customer() {
        return login(CUSTOMER, CUSTOMER_PW);
    }

    protected long pitchId(String name) {
        return pitchRepository.findAll().stream().filter(p -> p.getName().equals(name)).findFirst()
                .orElseThrow().getId();
    }

    protected Map<String, Object> booking(long pitchId, String date, String time, int duration) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pitchId", pitchId);
        m.put("date", date);
        m.put("startTime", time);
        m.put("durationMinutes", duration);
        return m;
    }

    /** Creates a booking as the given customer and returns the response. */
    protected Res book(String token, String pitch, String date, String time, int duration) {
        return post("/api/bookings", token, booking(pitchId(pitch), date, time, duration));
    }

    // ------------------------------------------------------------------ evidence

    /**
     * Records a black-box test case (actual output taken from the real response) and asserts it.
     * The case passes when the HTTP status matches and, if given, the error code matches.
     */
    protected Res bb(String fr, Evidence.Kind kind, String id, String condition, String input, String expected,
                     Res r, int expectedStatus, String expectedCode) {
        return bb(fr, kind, id, condition, input, expected, r, expectedStatus, expectedCode, null);
    }

    /** Same as {@link #bb(String, Evidence.Kind, String, String, String, String, Res, int, String)} with an extra check. */
    protected Res bb(String fr, Evidence.Kind kind, String id, String condition, String input, String expected,
                     Res r, int expectedStatus, String expectedCode, Boolean extraCheck) {
        return bb(fr, kind, id, condition, input, expected, r, expectedStatus, expectedCode, extraCheck, null);
    }

    protected Res bb(String fr, Evidence.Kind kind, String id, String condition, String input, String expected,
                     Res r, int expectedStatus, String expectedCode, Boolean extraCheck, String observation) {
        boolean pass = r.status() == expectedStatus
                && (expectedCode == null || expectedCode.equals(r.code()))
                && (extraCheck == null || extraCheck);
        String actual = describe(r);
        if (observation != null) {
            actual += "; " + observation;
        } else if (extraCheck != null) {
            actual += "; response checks " + (extraCheck ? "passed" : "failed");
        }
        Evidence.record(fr, kind, id, condition, input, expected, actual, pass, Evidence.testMethod());
        assertTrue(pass, id + ": expected HTTP " + expectedStatus + (expectedCode == null ? "" : " " + expectedCode)
                + (extraCheck == null ? "" : " (extra check " + extraCheck + ")") + " but got " + r.status() + " " + r.raw());
        return r;
    }

    // ------------------------------------------------------------------ data helpers

    @Autowired
    protected BookingRepository bookingRepository;
    @Autowired
    protected PaymentRepository paymentRepository;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    private PlatformTransactionManager txManager;

    /** Inserts a booking directly (bypassing booking rules) - used for past or boundary data. */
    protected String insertBooking(String customerEmail, String pitch, LocalDateTime start, int minutes,
                                   BookingStatus status, PaymentStatus paymentStatus) {
        return new TransactionTemplate(txManager).execute(tx -> {
            Booking b = new Booking();
            b.setReference("FP-T" + String.format("%05d", REF_SEQ.incrementAndGet()));
            b.setCustomer(userRepository.findByEmailIgnoreCase(customerEmail).orElseThrow());
            b.setPitch(pitchRepository.findById(pitchId(pitch)).orElseThrow());
            b.setStartTime(start);
            b.setEndTime(start.plusMinutes(minutes));
            b.setDurationMinutes(minutes);
            b.setTotalPrice(new BigDecimal("50.00"));
            b.setStatus(status);
            b.setCreatedAt(start.minusDays(2));
            b.setUpdatedAt(start.minusDays(2));
            bookingRepository.save(b);
            Payment p = new Payment();
            p.setBooking(b);
            p.setAmount(new BigDecimal("50.00"));
            p.setMethod(PaymentMethod.CASH_AT_FACILITY);
            p.setStatus(paymentStatus);
            p.setCreatedAt(b.getCreatedAt());
            p.setUpdatedAt(b.getCreatedAt());
            paymentRepository.save(p);
            return b.getReference();
        });
    }

    private static final java.util.concurrent.atomic.AtomicInteger REF_SEQ = new java.util.concurrent.atomic.AtomicInteger();

    protected long bookingId(String reference) {
        return bookingRepository.findByReference(reference).orElseThrow().getId();
    }

    protected long paymentId(String reference) {
        return paymentRepository.findByBookingId(bookingId(reference)).orElseThrow().getId();
    }

    protected long userId(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
    }

    /** Creates a booking through the API as the demo customer and returns its reference. */
    protected String bookAsCustomer(String pitch, String date, String time, int duration) {
        Res r = book(customer(), pitch, date, time, duration);
        if (r.status() != 201) {
            throw new IllegalStateException("Booking setup failed: " + r.raw());
        }
        return r.text("reference");
    }

    /** Creates an employee with the given permissions (via the admin API) and returns a token for it. */
    protected String employeeWith(String email, String... permissions) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("fullName", "Test Employee");
        req.put("email", email);
        req.put("phone", "0790000099");
        req.put("password", "Employee1");
        req.put("role", "EMPLOYEE");
        req.put("jobTitle", "Tester");
        req.put("permissions", java.util.List.of(permissions));
        Res r = post("/api/admin/employees", admin(), req);
        if (r.status() != 201) {
            throw new IllegalStateException("Employee setup failed: " + r.raw());
        }
        return login(email, "Employee1");
    }

    protected static String repeat(char c, int n) {
        return String.valueOf(c).repeat(n);
    }

    /** Short human readable summary of a response, used as the "Actual Output" of a test case. */
    public static String describe(Res r) {
        StringBuilder sb = new StringBuilder("HTTP ").append(r.status());
        JsonNode b = r.body();
        if (b == null) {
            if (r.raw() != null && !r.raw().isBlank() && r.raw().length() <= 160) {
                sb.append(" - ").append(r.raw().trim());
            }
            return sb.toString();
        }
        if (b.isArray()) {
            return sb.append(" - ").append(b.size()).append(" item(s)").toString();
        }
        if (b.has("code") && b.has("message")) {
            sb.append(" - ").append(b.get("code").asText()).append(": ").append(b.get("message").asText());
            JsonNode fe = b.get("fieldErrors");
            if (fe != null && !fe.isEmpty()) {
                java.util.List<String> names = new java.util.ArrayList<>();
                fe.fieldNames().forEachRemaining(names::add);
                sb.append(" [fields: ").append(String.join(", ", names)).append(']');
            }
            return sb.toString();
        }
        String[] keys = {"reference", "status", "totalPrice", "available", "name", "email", "role", "active",
                "hourlyPrice", "recipients", "count", "updated", "totalItems", "message"};
        boolean first = true;
        for (String k : keys) {
            if (b.has(k) && !b.get(k).isNull() && !b.get(k).isContainerNode()) {
                sb.append(first ? " - " : ", ").append(k).append('=').append(b.get(k).asText());
                first = false;
            }
        }
        if (b.has("token")) {
            sb.append(first ? " - " : ", ").append("token issued, role=").append(b.path("user").path("role").asText());
        }
        return sb.toString();
    }
}
