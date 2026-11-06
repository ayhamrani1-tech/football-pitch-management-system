package com.fpms.bdd;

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
import com.fpms.support.TestDataResetter;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Business-language step definitions shared by all feature files. Every step drives the real REST API
 * through MockMvc against the seeded test database (fixed clock: Monday 2026-11-09 08:00).
 *
 * <p>Paths and request bodies may contain placeholders: {@code {pitch:Falcon Arena}} (pitch id),
 * {@code {booking}} (reference of the last booking), {@code {bookingId}}, {@code {paymentId}},
 * {@code {user:email}} (user id) and {@code {saved:name}} (a value remembered from an earlier response).
 */
public class PitchBookingSteps {

    private static final Map<String, String[]> ACTORS = Map.of(
            "the administrator", new String[]{DemoDataSeeder.ADMIN_EMAIL, DemoDataSeeder.ADMIN_PASSWORD},
            "employee Rami", new String[]{DemoDataSeeder.STAFF_EMAIL, DemoDataSeeder.STAFF_PASSWORD},
            "receptionist Dana", new String[]{DemoDataSeeder.RECEPTION_EMAIL, DemoDataSeeder.RECEPTION_PASSWORD},
            "customer Ahmad", new String[]{DemoDataSeeder.CUSTOMER_EMAIL, DemoDataSeeder.CUSTOMER_PASSWORD},
            "customer Lina", new String[]{"lina@example.com", "Player@123"},
            "customer Omar", new String[]{"omar@example.com", "Player@123"});
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(pitch|user|saved):([^}]+)}|\\{(booking|bookingId|paymentId)}");
    private static final AtomicInteger REF_SEQ = new AtomicInteger();

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private TestDataResetter resetter;
    @Autowired
    private PitchRepository pitchRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PlatformTransactionManager txManager;

    private String token;
    private int status;
    private JsonNode body;
    private String raw;
    private String lastReference;
    private final Map<String, String> saved = new HashMap<>();
    private final List<Integer> parallelStatuses = new ArrayList<>();
    private final List<String> parallelCodes = new ArrayList<>();

    // ------------------------------------------------------------------ HTTP plumbing

    private record Response(int status, JsonNode body, String raw) {
    }

    private Response call(HttpMethod method, String path, String bearer, Object payload) {
        try {
            MockHttpServletRequestBuilder req = request(method, resolve(path));
            if (bearer != null) {
                req.header("Authorization", "Bearer " + bearer);
            }
            if (payload != null) {
                req.contentType(MediaType.APPLICATION_JSON)
                        .content(payload instanceof String s ? resolve(s) : mapper.writeValueAsString(payload));
            }
            MvcResult r = mvc.perform(req).andReturn();
            String text = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
            JsonNode json = text.isBlank() || !text.trim().matches("(?s)^[\\[{].*") ? null : mapper.readTree(text);
            return new Response(r.getResponse().getStatus(), json, text);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void send(HttpMethod method, String path, Object payload) {
        Response r = call(method, path, token, payload);
        status = r.status();
        body = r.body();
        raw = r.raw();
        if (body != null && body.hasNonNull("reference") && body.has("pitchId")) {
            lastReference = body.get("reference").asText();
        }
    }

    private String loginToken(String email, String password) {
        Response r = call(HttpMethod.POST, "/api/auth/login", null, Map.of("email", email, "password", password));
        assertEquals(200, r.status(), "login of " + email + " failed: " + r.raw());
        return r.body().get("token").asText();
    }

    private String[] actor(String name) {
        String[] credentials = ACTORS.get(name);
        assertNotNull(credentials, "Unknown actor '" + name + "'");
        return credentials;
    }

    private String resolve(String text) {
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String value;
            if (m.group(1) != null) {
                String arg = m.group(2);
                value = switch (m.group(1)) {
                    case "pitch" -> String.valueOf(pitchId(arg));
                    case "user" -> String.valueOf(userRepository.findByEmailIgnoreCase(arg).orElseThrow().getId());
                    default -> {
                        assertTrue(saved.containsKey(arg), "nothing remembered as " + arg);
                        yield saved.get(arg);
                    }
                };
            } else {
                assertNotNull(lastReference, "no booking was created in this scenario");
                Booking b = bookingRepository.findByReference(lastReference).orElseThrow();
                value = switch (m.group(3)) {
                    case "booking" -> lastReference;
                    case "bookingId" -> String.valueOf(b.getId());
                    default -> String.valueOf(paymentRepository.findByBookingId(b.getId()).orElseThrow().getId());
                };
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private long pitchId(String name) {
        return pitchRepository.findAll().stream().filter(p -> p.getName().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown pitch " + name)).getId();
    }

    private Map<String, Object> bookingRequest(String pitch, String date, String time, int minutes) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pitchId", pitchId(pitch));
        m.put("date", date);
        m.put("startTime", time);
        m.put("durationMinutes", minutes);
        return m;
    }

    private JsonNode field(String path) {
        JsonNode node = body;
        assertNotNull(node, "the response has no JSON body: " + raw);
        for (String part : path.split("\\.")) {
            node = part.matches("\\d+") ? node.path(Integer.parseInt(part)) : node.path(part);
        }
        return node;
    }

    private JsonNode items() {
        assertNotNull(body, "the response has no JSON body: " + raw);
        JsonNode list = body.isArray() ? body : body.path("items");
        assertTrue(list.isArray(), "the response is not a list: " + raw);
        return list;
    }

    private static String text(JsonNode node) {
        if (node.isNumber() && node.decimalValue().scale() > 0) {
            return node.decimalValue().stripTrailingZeros().toPlainString();
        }
        return node.asText();
    }

    private static boolean sameValue(String expected, JsonNode actual) {
        if (actual.isNumber()) {
            try {
                return new BigDecimal(expected).compareTo(actual.decimalValue()) == 0;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return expected.equals(actual.asText());
    }

    // ------------------------------------------------------------------ Given

    @Given("the facility has been reset with its demo data")
    public void resetFacility() {
        resetter.reset();
        token = null;
    }

    @Given("I am a guest visitor")
    public void guest() {
        token = null;
    }

    @Given("I am logged in as {string}")
    public void loggedInAs(String actor) {
        String[] c = actor(actor);
        token = loginToken(c[0], c[1]);
    }

    @Given("I am logged in with email {string} and password {string}")
    public void loggedInWith(String email, String password) {
        token = loginToken(email, password);
    }

    @Given("{string} has booked {string} on {string} at {string} for {int} minutes")
    public void actorHasBooked(String actor, String pitch, String date, String time, int minutes) {
        String[] c = actor(actor);
        Response r = call(HttpMethod.POST, "/api/bookings", loginToken(c[0], c[1]), bookingRequest(pitch, date, time, minutes));
        assertEquals(201, r.status(), "booking setup failed: " + r.raw());
        lastReference = r.body().get("reference").asText();
    }

    @Given("the administrator has confirmed that booking")
    public void adminConfirmedBooking() {
        Response r = call(HttpMethod.POST, "/api/admin/bookings/{bookingId}/confirm", adminToken(), null);
        assertEquals(200, r.status(), r.raw());
    }

    @Given("the administrator has recorded a cash payment for that booking")
    public void adminRecordedCash() {
        Response r = call(HttpMethod.POST, "/api/admin/payments/{paymentId}/confirm", adminToken(),
                Map.of("method", "CASH_AT_FACILITY", "note", "Paid at desk"));
        assertEquals(200, r.status(), r.raw());
    }

    @Given("{string} has a {word} booking at {string} starting {string} for {int} minutes with payment {word}")
    public void storedBooking(String actor, String bookingStatus, String pitch, String start, int minutes, String paymentStatus) {
        String email = actor(actor)[0];
        LocalDateTime startTime = LocalDateTime.parse(start);
        lastReference = new TransactionTemplate(txManager).execute(tx -> {
            Booking b = new Booking();
            b.setReference("FP-B" + String.format("%05d", REF_SEQ.incrementAndGet()));
            b.setCustomer(userRepository.findByEmailIgnoreCase(email).orElseThrow());
            b.setPitch(pitchRepository.findById(pitchId(pitch)).orElseThrow());
            b.setStartTime(startTime);
            b.setEndTime(startTime.plusMinutes(minutes));
            b.setDurationMinutes(minutes);
            b.setTotalPrice(new BigDecimal("50.00"));
            b.setStatus(BookingStatus.valueOf(bookingStatus));
            b.setCreatedAt(startTime.minusDays(2));
            b.setUpdatedAt(startTime.minusDays(2));
            bookingRepository.save(b);
            Payment p = new Payment();
            p.setBooking(b);
            p.setAmount(new BigDecimal("50.00"));
            p.setMethod(PaymentMethod.CASH_AT_FACILITY);
            p.setStatus(PaymentStatus.valueOf(paymentStatus));
            p.setCreatedAt(b.getCreatedAt());
            p.setUpdatedAt(b.getCreatedAt());
            paymentRepository.save(p);
            return b.getReference();
        });
    }

    @Given("the administrator has created the employee {string} with permissions {string}")
    public void employeeCreated(String email, String permissions) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("fullName", "Test Employee");
        req.put("email", email);
        req.put("phone", "0790000099");
        req.put("password", "Employee1");
        req.put("role", "EMPLOYEE");
        req.put("jobTitle", "Tester");
        req.put("permissions", permissions.isBlank() ? List.of() : List.of(permissions.split("\\s*,\\s*")));
        Response r = call(HttpMethod.POST, "/api/admin/employees", adminToken(), req);
        assertEquals(201, r.status(), r.raw());
    }

    private String adminToken() {
        return loginToken(DemoDataSeeder.ADMIN_EMAIL, DemoDataSeeder.ADMIN_PASSWORD);
    }

    // ------------------------------------------------------------------ When

    @When("I register with the following details:")
    public void register(DataTable table) {
        Map<String, String> form = new LinkedHashMap<>(table.asMap(String.class, String.class));
        form.putIfAbsent("confirmPassword", form.get("password"));
        send(HttpMethod.POST, "/api/auth/register", form);
    }

    @When("I log in with email {string} and password {string}")
    public void logIn(String email, String password) {
        send(HttpMethod.POST, "/api/auth/login", Map.of("email", email, "password", password));
        if (status == 200) {
            token = body.get("token").asText();
        }
    }

    @When("I log in with email {string} and a wrong password {int} times")
    public void wrongPassword(String email, int times) {
        for (int i = 0; i < times; i++) {
            send(HttpMethod.POST, "/api/auth/login", Map.of("email", email, "password", "Wrong-password-1"));
        }
    }

    @When("I log out")
    public void logOut() {
        send(HttpMethod.POST, "/api/auth/logout", null);
    }

    @When("I book {string} on {string} at {string} for {int} minutes")
    public void book(String pitch, String date, String time, int minutes) {
        send(HttpMethod.POST, "/api/bookings", bookingRequest(pitch, date, time, minutes));
    }

    @When("I cancel that booking")
    public void cancelBooking() {
        send(HttpMethod.POST, "/api/bookings/{booking}/cancel", null);
    }

    @When("I send a {word} request to {string}")
    public void sendRequest(String method, String path) {
        send(HttpMethod.valueOf(method), path, null);
    }

    @When("I send a {word} request to {string} with:")
    public void sendRequestWith(String method, String path, String json) {
        send(HttpMethod.valueOf(method), path, json);
    }

    @When("{int} different customers try to book {string} on {string} at {string} for {int} minutes at the same time")
    public void concurrentBookings(int customers, String pitch, String date, String time, int minutes) throws Exception {
        List<String> emails = userRepository.findAll().stream()
                .filter(u -> u.getRole() == com.fpms.domain.Role.CUSTOMER).map(u -> u.getEmail()).sorted().limit(customers).toList();
        assertEquals(customers, emails.size(), "not enough demo customers");
        List<String> tokens = new ArrayList<>();
        for (String email : emails) {
            tokens.add(loginToken(email, email.equals(DemoDataSeeder.CUSTOMER_EMAIL) ? DemoDataSeeder.CUSTOMER_PASSWORD : "Player@123"));
        }
        Map<String, Object> req = bookingRequest(pitch, date, time, minutes);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(customers);
        try {
            List<Future<Response>> futures = new ArrayList<>();
            for (String t : tokens) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return call(HttpMethod.POST, "/api/bookings", t, req);
                }));
            }
            start.countDown();
            for (Future<Response> f : futures) {
                Response r = f.get();
                parallelStatuses.add(r.status());
                parallelCodes.add(r.body() == null ? null : r.body().path("code").asText(null));
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @When("I remember the response field {string} as {string}")
    public void remember(String path, String name) {
        saved.put(name, text(field(path)));
    }

    // ------------------------------------------------------------------ Then

    @Then("the response status should be {int}")
    public void statusShouldBe(int expected) {
        assertEquals(expected, status, "unexpected status, body: " + raw);
    }

    @Then("the error code should be {string}")
    public void errorCodeShouldBe(String code) {
        assertEquals(code, field("code").asText(), raw);
    }

    @Then("the field errors should include {string}")
    public void fieldErrorsInclude(String fieldName) {
        assertTrue(field("fieldErrors").has(fieldName), raw);
    }

    @Then("the response field {string} should be {string}")
    public void fieldShouldBe(String path, String expectedText) {
        String expected = resolve(expectedText);
        JsonNode node = field(path);
        assertFalse(node.isMissingNode(), "missing field " + path + " in " + raw);
        assertTrue(sameValue(expected, node), path + ": expected " + expected + " but was " + text(node));
    }

    @Then("the response field {string} should start with {string}")
    public void fieldStartsWith(String path, String prefix) {
        assertTrue(field(path).asText().startsWith(prefix), path + " = " + field(path).asText());
    }

    @Then("the response field {string} should not be empty")
    public void fieldNotEmpty(String path) {
        JsonNode node = field(path);
        assertFalse(node.isMissingNode() || node.isNull() || node.asText().isEmpty() && node.isEmpty(), path + " in " + raw);
    }

    @Then("the response field {string} should contain {int} item(s)")
    public void fieldHasItems(String path, int count) {
        assertEquals(count, field(path).size(), raw);
    }

    @Then("the response should contain {int} item(s)")
    public void responseHasItems(int count) {
        assertEquals(count, items().size(), raw);
    }

    @Then("the response should contain at least {int} item(s)")
    public void responseHasAtLeast(int count) {
        assertTrue(items().size() >= count, "expected at least " + count + " items: " + raw);
    }

    @Then("every item should have {string} equal to {string}")
    public void everyItem(String path, String expected) {
        for (JsonNode item : items()) {
            JsonNode node = item;
            for (String part : path.split("\\.")) {
                node = node.path(part);
            }
            assertTrue(sameValue(expected, node), path + " of " + item);
        }
    }

    @Then("an item should have {string} equal to {string}")
    public void someItem(String path, String expected) {
        assertTrue(StreamSupport.stream(items().spliterator(), false).anyMatch(i -> sameValue(expected, i.path(path))),
                "no item with " + path + "=" + expected + " in " + raw);
    }

    @Then("no item should have {string} equal to {string}")
    public void noItem(String path, String expected) {
        assertTrue(StreamSupport.stream(items().spliterator(), false).noneMatch(i -> sameValue(expected, i.path(path))),
                "an item with " + path + "=" + expected + " exists in " + raw);
    }

    @Then("{int} slot(s) should have status {string}")
    public void slotsWithStatus(int count, String slotStatus) {
        long n = StreamSupport.stream(field("slots").spliterator(), false)
                .filter(s -> slotStatus.equals(s.path("status").asText())).count();
        assertEquals(count, n, raw);
    }

    @Then("{string} should have a notification of type {string}")
    public void hasNotification(String actor, String type) {
        String[] c = actor(actor);
        Response r = call(HttpMethod.GET, "/api/notifications", loginToken(c[0], c[1]), null);
        assertEquals(200, r.status());
        assertTrue(StreamSupport.stream(r.body().spliterator(), false).anyMatch(n -> type.equals(n.path("type").asText())),
                actor + " has no " + type + " notification: " + r.raw());
    }

    @Then("exactly {int} request(s) should succeed and {int} should be rejected with status {int}")
    public void parallelOutcome(int created, int rejected, int rejectedStatus) {
        assertEquals(created, parallelStatuses.stream().filter(s -> s == 201).count(), parallelStatuses.toString());
        assertEquals(rejected, parallelStatuses.stream().filter(s -> s == rejectedStatus).count(),
                parallelStatuses + " " + parallelCodes);
    }

    @Then("there should be exactly {int} active booking(s) at {string} on {string}")
    public void activeBookingsAt(int expected, String pitch, String date) {
        LocalDate day = LocalDate.parse(date);
        long n = new TransactionTemplate(txManager).execute(tx -> bookingRepository
                .findOverlapping(pitchId(pitch), day.atStartOfDay(), day.atTime(LocalTime.MAX), BookingStatus.OCCUPYING)
                .size()).longValue();
        assertEquals(expected, n);
    }
}
