package com.fpms.integration;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentStatus;
import com.fpms.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Seeds the full demonstration data set (including a month of booking history) and verifies that the
 * generated data respects the same business rules the application enforces for real bookings.
 */
@TestPropertySource(properties = "app.seed.demo-bookings=true")
class DemoDataSeederIntegrationTest extends ApiTestSupport {

    @Autowired
    private PlatformTransactionManager txManager;

    private record Row(String ref, long pitchId, String pitch, LocalDateTime start, LocalDateTime end, int minutes,
                       BookingStatus status, String customer, PaymentStatus payment, boolean paidAtSet,
                       java.math.BigDecimal price, java.math.BigDecimal paymentAmount) {
    }

    private List<Row> rows() {
        return new TransactionTemplate(txManager).execute(tx -> {
            Map<Long, Payment> payments = paymentRepository.findAll().stream()
                    .collect(Collectors.toMap(p -> p.getBooking().getId(), p -> p));
            List<Row> out = new ArrayList<>();
            for (Booking b : bookingRepository.findAll()) {
                Payment p = payments.get(b.getId());
                out.add(new Row(b.getReference(), b.getPitch().getId(), b.getPitch().getName(), b.getStartTime(),
                        b.getEndTime(), b.getDurationMinutes(), b.getStatus(), b.getCustomer().getEmail(),
                        p == null ? null : p.getStatus(), p != null && p.getPaidAt() != null,
                        b.getTotalPrice(), p == null ? null : p.getAmount()));
            }
            return out;
        });
    }

    @Test
    void seededBookingsAreConsistent() {
        List<Row> rows = rows();
        assertTrue(rows.size() > 50, "a month of history is generated, got " + rows.size());

        Set<String> refs = new HashSet<>();
        for (Row r : rows) {
            assertTrue(refs.add(r.ref()), "duplicate reference " + r.ref());
            assertTrue(r.ref().matches("FP-\\d{6}-[A-Z2-9]{5}"), r.ref());
            assertEquals(r.start().plusMinutes(r.minutes()), r.end(), r.ref());
            assertEquals(0, r.minutes() % 30, r.ref());
            assertTrue(r.minutes() >= 60 && r.minutes() <= 180, r.ref());
            assertNotNull(r.payment(), "every booking has a payment record: " + r.ref());
            assertEquals(0, r.price().compareTo(r.paymentAmount()), r.ref());
            assertTrue(r.price().signum() > 0, r.ref());
            if (r.status() == BookingStatus.COMPLETED) {
                assertEquals(PaymentStatus.PAID, r.payment(), r.ref());
                assertTrue(r.paidAtSet(), r.ref());
            }
            if (r.payment() == PaymentStatus.REFUNDED) {
                assertEquals(BookingStatus.CANCELLED, r.status(), r.ref());
            }
            if (r.status() == BookingStatus.PENDING) {
                assertTrue(r.start().isAfter(LocalDateTime.parse("2026-11-09T08:00")), "pending bookings are upcoming");
            }
        }
    }

    @Test
    void seededActiveBookingsNeverOverlap() {
        List<Row> active = rows().stream().filter(r -> BookingStatus.OCCUPYING.contains(r.status())).toList();
        assertFalse(active.isEmpty());
        for (int i = 0; i < active.size(); i++) {
            for (int j = i + 1; j < active.size(); j++) {
                Row a = active.get(i);
                Row b = active.get(j);
                boolean overlap = a.pitchId() == b.pitchId()
                        && a.start().isBefore(b.end()) && b.start().isBefore(a.end());
                assertFalse(overlap, a.ref() + " overlaps " + b.ref());
            }
        }
    }

    @Test
    void seededBookingsAvoidMaintenanceAndIncludeDemoGame() {
        List<Row> rows = rows();
        LocalDateTime blockStart = LocalDateTime.parse("2026-11-12T09:00");
        LocalDateTime blockEnd = LocalDateTime.parse("2026-11-12T13:00");
        assertTrue(rows.stream().noneMatch(r -> r.pitch().equals("Eagle Park")
                && r.start().isBefore(blockEnd) && blockStart.isBefore(r.end())));
        LocalDateTime demoStart = LocalDateTime.parse("2026-11-14T19:00");
        LocalDateTime demoEnd = demoStart.plusMinutes(90);
        assertTrue(rows.stream().anyMatch(r -> r.pitch().equals("Falcon Arena")
                && BookingStatus.OCCUPYING.contains(r.status())
                && r.start().isBefore(demoEnd) && demoStart.isBefore(r.end())),
                "the guaranteed demo game slot (Falcon Arena, Sat 19:00-20:30) is occupied");
        assertTrue(rows.stream().noneMatch(r -> r.pitch().equals("Training Ground B")), "inactive pitch gets no bookings");
    }

    @Test
    void seededHistoryIsVisibleThroughTheApi() {
        Res history = get("/api/bookings/my", customer());
        assertEquals(200, history.status());
        assertTrue(history.body().size() > 0);
        String admin = admin();
        Res report = get("/api/admin/reports?from=2026-10-10&to=2026-11-08", admin);
        assertEquals(200, report.status());
        assertTrue(report.body().path("totals").path("totalBookings").asInt() > 0, report.raw());
        assertTrue(report.body().path("totals").path("revenue").decimalValue().signum() > 0, report.raw());

        Res dashboard = get("/api/admin/dashboard", admin);
        assertEquals(200, dashboard.status());
        List<Row> rows = rows();
        Map<BookingStatus, Long> byStatus = rows.stream().collect(Collectors.groupingBy(Row::status, Collectors.counting()));
        assertEquals(rows.size(), dashboard.body().path("totalBookings").asLong());
        assertEquals(byStatus.getOrDefault(BookingStatus.PENDING, 0L), dashboard.body().path("pendingBookings").asLong());
        assertEquals(byStatus.getOrDefault(BookingStatus.CONFIRMED, 0L), dashboard.body().path("confirmedBookings").asLong());
        assertEquals(byStatus.getOrDefault(BookingStatus.COMPLETED, 0L), dashboard.body().path("completedBookings").asLong());
        assertEquals(byStatus.getOrDefault(BookingStatus.CANCELLED, 0L), dashboard.body().path("cancelledBookings").asLong());
        assertEquals(byStatus.getOrDefault(BookingStatus.REJECTED, 0L), dashboard.body().path("rejectedBookings").asLong());
        assertEquals(rows.stream().filter(r -> r.payment() == PaymentStatus.PENDING_VERIFICATION).count(),
                dashboard.body().path("paymentsAwaitingVerification").asLong());
        java.math.BigDecimal paid = rows.stream().filter(r -> r.payment() == PaymentStatus.PAID)
                .map(Row::paymentAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        assertEquals(0, paid.compareTo(dashboard.body().path("revenue").decimalValue()),
                "dashboard revenue equals the sum of PAID payment records");

        Res customers = get("/api/admin/customers", admin);
        assertEquals(200, customers.status());
        assertTrue(customers.body().size() >= 8);
        Res detail = get("/api/admin/customers/" + userId(CUSTOMER), admin);
        assertEquals(200, detail.status(), detail.raw());

        Res csv = get("/api/admin/reports/export.csv?from=2026-10-10&to=2026-11-08", admin);
        assertEquals(200, csv.status());
        assertTrue(csv.raw().lines().count() > 10, "CSV contains the seeded bookings");
    }
}
