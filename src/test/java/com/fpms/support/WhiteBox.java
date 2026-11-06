package com.fpms.support;

import com.fpms.domain.BlockType;
import com.fpms.domain.BlockedTime;
import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentMethod;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.PitchSize;
import com.fpms.domain.PricingRule;
import com.fpms.domain.PricingRuleType;
import com.fpms.domain.Role;
import com.fpms.domain.SurfaceType;
import com.fpms.domain.User;
import com.fpms.domain.WorkingHours;
import com.fpms.exception.ApiException;
import com.fpms.security.AppUserPrincipal;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Helpers for the white-box (statement / branch) unit tests. Each documented case runs the unit
 * under test, turns the outcome into a short canonical text ("returns X" or
 * "throws 400 VALIDATION_FAILED [field]"), records it as evidence and asserts it equals the
 * expected outcome written in the test.
 */
public final class WhiteBox {

    public static final ZoneId ZONE = ZoneId.systemDefault();
    /** Monday 9 November 2026, 08:00 - the same fixed instant used by the integration tests. */
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 9, 8, 0);
    public static final Clock CLOCK = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);

    private WhiteBox() {
    }

    @FunctionalInterface
    public interface Action {
        Object run() throws Exception;
    }

    public static String outcome(Action action) {
        try {
            return "returns " + render(action.run());
        } catch (ApiException ex) {
            String s = "throws " + ex.getStatus().value() + " " + ex.getCode();
            if (!ex.getFieldErrors().isEmpty()) {
                s += " " + new TreeSet<>(ex.getFieldErrors().keySet());
            }
            return s;
        } catch (Exception ex) {
            return "throws " + ex.getClass().getSimpleName();
        }
    }

    public static String render(Object v) {
        if (v == null) {
            return "null";
        }
        if (v instanceof Map<?, ?> m) {
            return m.isEmpty() ? "no errors"
                    : "errors " + m.keySet().stream().map(String::valueOf).collect(Collectors.toCollection(TreeSet::new));
        }
        if (v instanceof Collection<?> c) {
            return c.size() + " item(s)";
        }
        if (v instanceof BigDecimal b) {
            return b.toPlainString();
        }
        if (v instanceof Optional<?> o) {
            return o.isPresent() ? "present " + render(o.get()) : "empty";
        }
        return String.valueOf(v);
    }

    public static void check(String fr, Evidence.Kind kind, String id, String condition, String input,
                             String expected, Action action) {
        String actual = outcome(action);
        boolean pass = expected.equals(actual);
        String test = StackWalker.getInstance().walk(s -> s
                .filter(f -> !f.getClassName().equals(WhiteBox.class.getName()))
                .findFirst()
                .map(f -> f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName())
                .orElse("?"));
        Evidence.record(fr, kind, id, condition, input, expected, actual, pass, test);
        assertEquals(expected, actual, id);
    }

    // ------------------------------------------------------------------ fixtures

    public static Pitch pitch(long id, String price, String open, String close) {
        Pitch p = new Pitch();
        p.setId(id);
        p.setName("Pitch " + id);
        p.setDescription("Test pitch number " + id + " with floodlights");
        p.setLocation("Test Park");
        p.setSize(PitchSize.FIVE_A_SIDE);
        p.setSurface(SurfaceType.ARTIFICIAL_TURF);
        p.setCapacity(12);
        p.setHourlyPrice(new BigDecimal(price));
        p.setOpenTime(LocalTime.parse(open));
        p.setCloseTime(LocalTime.parse(close));
        p.setActive(true);
        p.setCreatedAt(NOW);
        p.setUpdatedAt(NOW);
        return p;
    }

    public static User user(long id, Role role, Permission... permissions) {
        User u = new User("user" + id + "@example.com", "HASH", "User " + id, "+962790000000", role, NOW.minusDays(10));
        u.setId(id);
        if (permissions.length > 0) {
            u.setPermissions(EnumSet.copyOf(Set.of(permissions)));
        }
        return u;
    }

    public static AppUserPrincipal principal(Role role, Permission... permissions) {
        return AppUserPrincipal.from(user(role == Role.ADMIN ? 1 : role == Role.EMPLOYEE ? 2 : 4, role, permissions));
    }

    public static Booking booking(long id, User customer, Pitch pitch, LocalDateTime start, int minutes, BookingStatus status) {
        Booking b = new Booking();
        b.setId(id);
        b.setReference("FP-261110-T" + String.format("%04d", id));
        b.setCustomer(customer);
        b.setPitch(pitch);
        b.setStartTime(start);
        b.setEndTime(start.plusMinutes(minutes));
        b.setDurationMinutes(minutes);
        b.setTotalPrice(new BigDecimal("50.00"));
        b.setStatus(status);
        b.setCreatedAt(NOW.minusDays(1));
        b.setUpdatedAt(NOW.minusDays(1));
        return b;
    }

    public static Payment payment(long id, Booking booking, PaymentStatus status) {
        Payment p = new Payment();
        p.setId(id);
        p.setBooking(booking);
        p.setAmount(booking.getTotalPrice());
        p.setMethod(PaymentMethod.CASH_AT_FACILITY);
        p.setStatus(status);
        p.setCreatedAt(NOW.minusDays(1));
        p.setUpdatedAt(NOW.minusDays(1));
        booking.setPayment(p);
        return p;
    }

    public static PricingRule rule(String name, PricingRuleType type, String percent, Set<DayOfWeek> days,
                                   LocalTime start, LocalTime end) {
        PricingRule r = new PricingRule();
        r.setName(name);
        r.setRuleType(type);
        r.setPercentChange(new BigDecimal(percent));
        r.setDays(days);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setActive(true);
        r.setCreatedAt(NOW);
        return r;
    }

    public static BlockedTime block(Pitch pitch, LocalDateTime start, LocalDateTime end) {
        BlockedTime b = new BlockedTime();
        b.setPitch(pitch);
        b.setBlockType(BlockType.MAINTENANCE);
        b.setStartTime(start);
        b.setEndTime(end);
        b.setReason("Turf repair");
        b.setCreatedAt(NOW);
        return b;
    }

    public static WorkingHours hours(DayOfWeek day, boolean open, String from, String to) {
        return new WorkingHours(day, open, LocalTime.parse(from), LocalTime.parse(to));
    }
}
