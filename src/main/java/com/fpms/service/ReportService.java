package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.dto.ReportDtos.CustomerRow;
import com.fpms.dto.ReportDtos.Granularity;
import com.fpms.dto.ReportDtos.PeriodRow;
import com.fpms.dto.ReportDtos.PitchRow;
import com.fpms.dto.ReportDtos.ReportDto;
import com.fpms.dto.ReportDtos.Totals;
import com.fpms.dto.ReportDtos.UtilizationRow;
import com.fpms.exception.ApiException;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Booking, revenue, utilisation and customer-activity reports computed from stored bookings. */
@Service
public class ReportService {

    public static final int MAX_RANGE_DAYS = 366;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");

    private final BookingRepository bookingRepository;
    private final PitchRepository pitchRepository;
    private final UserRepository userRepository;
    private final AvailabilityService availabilityService;
    private final SettingsService settingsService;

    public ReportService(BookingRepository bookingRepository, PitchRepository pitchRepository,
                         UserRepository userRepository, AvailabilityService availabilityService,
                         SettingsService settingsService) {
        this.bookingRepository = bookingRepository;
        this.pitchRepository = pitchRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
        this.settingsService = settingsService;
    }

    public static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw ApiException.validation(Map.of("from", "Both from and to dates are required"));
        }
        if (to.isBefore(from)) {
            throw ApiException.validation(Map.of("to", "The end date must not be before the start date"));
        }
        if (to.toEpochDay() - from.toEpochDay() + 1 > MAX_RANGE_DAYS) {
            throw ApiException.validation(Map.of("to", "The report range cannot exceed " + MAX_RANGE_DAYS + " days"));
        }
    }

    @Transactional(readOnly = true)
    public ReportDto generate(LocalDate from, LocalDate to, Granularity granularity) {
        validateRange(from, to);
        Granularity g = granularity == null ? Granularity.DAILY : granularity;
        List<Booking> bookings = bookingRepository.findStartingBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        List<Pitch> pitches = pitchRepository.findAllByOrderByNameAsc();
        Map<Long, Double> availableHours = new LinkedHashMap<>();
        for (Pitch p : pitches) {
            double hours = 0;
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                hours += availabilityService.operatingWindow(p, d)
                        .map(w -> Duration.between(w.open(), w.close()).toMinutes() / 60.0)
                        .orElse(0.0);
            }
            availableHours.put(p.getId(), hours);
        }
        long newCustomers = userRepository.countByRoleAndCreatedAtBetween(Role.CUSTOMER, from.atStartOfDay(),
                to.plusDays(1).atStartOfDay());
        return build(from, to, g, bookings, pitches, availableHours, newCustomers, settingsService.getPolicy().currency());
    }

    /** Pure aggregation, separated from data access so it can be unit tested directly. */
    static ReportDto build(LocalDate from, LocalDate to, Granularity g, List<Booking> bookings, List<Pitch> pitches,
                           Map<Long, Double> availableHours, long newCustomers, String currency) {
        Map<String, long[]> counts = new TreeMap<>();
        Map<String, BigDecimal> revenueByPeriod = new TreeMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            String key = periodKey(d, g);
            counts.putIfAbsent(key, new long[6]);
            revenueByPeriod.putIfAbsent(key, BigDecimal.ZERO);
        }
        Map<Long, PitchAcc> pitchAcc = new LinkedHashMap<>();
        pitches.forEach(p -> pitchAcc.put(p.getId(), new PitchAcc(p.getName())));
        Map<Long, CustomerAcc> customerAcc = new LinkedHashMap<>();

        long completed = 0;
        long cancelled = 0;
        long rejected = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        double bookedHours = 0;

        for (Booking b : bookings) {
            String key = periodKey(b.getStartTime().toLocalDate(), g);
            long[] c = counts.computeIfAbsent(key, k -> new long[6]);
            c[0]++;
            c[1 + b.getStatus().ordinal()]++;
            BigDecimal paid = paidAmount(b);
            revenueByPeriod.merge(key, paid, BigDecimal::add);
            revenue = revenue.add(paid);

            if (b.getStatus() == BookingStatus.COMPLETED) {
                completed++;
            } else if (b.getStatus() == BookingStatus.CANCELLED) {
                cancelled++;
            } else if (b.getStatus() == BookingStatus.REJECTED) {
                rejected++;
            }

            CustomerAcc ca = customerAcc.computeIfAbsent(b.getCustomer().getId(),
                    id -> new CustomerAcc(b.getCustomer().getFullName(), b.getCustomer().getEmail()));
            ca.bookings++;
            ca.paid = ca.paid.add(paid);
            if (b.getStatus() == BookingStatus.CANCELLED) {
                ca.cancellations++;
            }
            if (ca.last == null || b.getStartTime().isAfter(ca.last)) {
                ca.last = b.getStartTime();
            }

            if (BookingStatus.OCCUPYING.contains(b.getStatus())) {
                double hours = b.getDurationMinutes() / 60.0;
                bookedHours += hours;
                PitchAcc pa = pitchAcc.computeIfAbsent(b.getPitch().getId(), id -> new PitchAcc(b.getPitch().getName()));
                pa.bookings++;
                pa.hours += hours;
                pa.revenue = pa.revenue.add(paid);
            }
        }

        List<PeriodRow> trend = new ArrayList<>();
        counts.forEach((k, c) -> trend.add(new PeriodRow(k, c[0], c[1], c[2], c[4], c[3], c[5],
                revenueByPeriod.getOrDefault(k, BigDecimal.ZERO))));

        List<PitchRow> top = new ArrayList<>();
        List<UtilizationRow> utilization = new ArrayList<>();
        pitchAcc.forEach((id, pa) -> {
            top.add(new PitchRow(id, pa.name, pa.bookings, round1(pa.hours), pa.revenue));
            double avail = availableHours.getOrDefault(id, 0.0);
            utilization.add(new UtilizationRow(id, pa.name, round1(pa.hours), round1(avail), utilizationPercent(pa.hours, avail)));
        });
        top.sort(Comparator.comparingLong(PitchRow::bookings).reversed().thenComparing(PitchRow::pitchName));
        utilization.sort(Comparator.comparingDouble(UtilizationRow::utilizationPercent).reversed());

        List<CustomerRow> customers = new ArrayList<>();
        customerAcc.forEach((id, ca) -> customers.add(new CustomerRow(id, ca.name, ca.email, ca.bookings,
                ca.cancellations, ca.paid, ca.last)));
        customers.sort(Comparator.comparingLong(CustomerRow::bookings).reversed().thenComparing(CustomerRow::customerName));

        long total = bookings.size();
        long effective = total - cancelled - rejected;
        Totals totals = new Totals(total, effective, completed, cancelled, rejected, percent(cancelled, total),
                revenue, round1(bookedHours), newCustomers, customerAcc.size());
        return new ReportDto(from, to, g, currency, totals, trend, top, utilization,
                customers.size() > 10 ? customers.subList(0, 10) : customers);
    }

    public static String periodKey(LocalDate date, Granularity g) {
        return switch (g) {
            case DAILY -> date.toString();
            case WEEKLY -> "Week of " + date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTHLY -> MONTH.format(date);
        };
    }

    static BigDecimal paidAmount(Booking b) {
        return b.getPayment() != null && b.getPayment().getStatus() == PaymentStatus.PAID
                ? b.getPayment().getAmount() : BigDecimal.ZERO;
    }

    public static double utilizationPercent(double bookedHours, double availableHours) {
        if (availableHours <= 0) {
            return 0.0;
        }
        return round1(Math.min(100.0, bookedHours * 100.0 / availableHours));
    }

    public static double percent(long part, long total) {
        return total == 0 ? 0.0 : round1(part * 100.0 / total);
    }

    static double round1(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    /** CSV export of the bookings in a range (for spreadsheets). */
    @Transactional(readOnly = true)
    public String exportCsv(LocalDate from, LocalDate to) {
        validateRange(from, to);
        StringBuilder sb = new StringBuilder("Reference,Pitch,Customer,Email,Start,End,Duration (min),Status,Total,Payment Status\n");
        for (Booking b : bookingRepository.findStartingBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay())) {
            sb.append(csv(b.getReference())).append(',')
                    .append(csv(b.getPitch().getName())).append(',')
                    .append(csv(b.getCustomer().getFullName())).append(',')
                    .append(csv(b.getCustomer().getEmail())).append(',')
                    .append(b.getStartTime()).append(',')
                    .append(b.getEndTime()).append(',')
                    .append(b.getDurationMinutes()).append(',')
                    .append(b.getStatus()).append(',')
                    .append(b.getTotalPrice()).append(',')
                    .append(b.getPayment() == null ? "" : b.getPayment().getStatus()).append('\n');
        }
        return sb.toString();
    }

    static String csv(String v) {
        if (v == null) {
            return "";
        }
        String safe = v;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    private static final class PitchAcc {
        private final String name;
        private long bookings;
        private double hours;
        private BigDecimal revenue = BigDecimal.ZERO;

        private PitchAcc(String name) {
            this.name = name;
        }
    }

    private static final class CustomerAcc {
        private final String name;
        private final String email;
        private long bookings;
        private long cancellations;
        private BigDecimal paid = BigDecimal.ZERO;
        private LocalDateTime last;

        private CustomerAcc(String name, String email) {
            this.name = name;
            this.email = email;
        }
    }
}
