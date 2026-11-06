package com.fpms.service;

import com.fpms.domain.BlockedTime;
import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.PricingRule;
import com.fpms.domain.WorkingHours;
import com.fpms.dto.PitchDtos.AvailabilityDto;
import com.fpms.dto.PitchDtos.TimeSlotDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.BlockedTimeRepository;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PricingRuleRepository;
import com.fpms.repository.WorkingHoursRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Operating-hours, time-slot and conflict logic shared by browsing and booking. */
@Service
public class AvailabilityService {

    public static final String AVAILABLE = "AVAILABLE";
    public static final String BOOKED = "BOOKED";
    public static final String BLOCKED = "BLOCKED";
    public static final String PAST = "PAST";

    private final WorkingHoursRepository workingHoursRepository;
    private final BookingRepository bookingRepository;
    private final BlockedTimeRepository blockedTimeRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final PricingService pricingService;
    private final SettingsService settingsService;
    private final Clock clock;

    public AvailabilityService(WorkingHoursRepository workingHoursRepository, BookingRepository bookingRepository,
                               BlockedTimeRepository blockedTimeRepository, PricingRuleRepository pricingRuleRepository,
                               PricingService pricingService, SettingsService settingsService, Clock clock) {
        this.workingHoursRepository = workingHoursRepository;
        this.bookingRepository = bookingRepository;
        this.blockedTimeRepository = blockedTimeRepository;
        this.pricingRuleRepository = pricingRuleRepository;
        this.pricingService = pricingService;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    public record OperatingWindow(LocalTime open, LocalTime close) {
    }

    /** Intersection of the pitch's own hours and the facility working hours for that weekday. */
    @Transactional(readOnly = true)
    public Optional<OperatingWindow> operatingWindow(Pitch pitch, LocalDate date) {
        Optional<WorkingHours> wh = workingHoursRepository.findByDayOfWeek(date.getDayOfWeek());
        if (wh.isEmpty() || !wh.get().isOpen()) {
            return Optional.empty();
        }
        LocalTime open = max(pitch.getOpenTime(), wh.get().getOpenTime());
        LocalTime close = min(pitch.getCloseTime(), wh.get().getCloseTime());
        if (!close.isAfter(open)) {
            return Optional.empty();
        }
        return Optional.of(new OperatingWindow(open, close));
    }

    @Transactional(readOnly = true)
    public AvailabilityDto availability(Pitch pitch, LocalDate date) {
        BookingPolicy policy = settingsService.getPolicy();
        Optional<OperatingWindow> window = operatingWindow(pitch, date);
        if (window.isEmpty()) {
            return new AvailabilityDto(pitch.getId(), date, false, null, null, List.of(),
                    "The facility is closed on this day");
        }
        OperatingWindow w = window.get();
        LocalDateTime dayStart = date.atTime(w.open());
        LocalDateTime dayEnd = date.atTime(w.close());
        List<Booking> bookings = bookingRepository.findOverlapping(pitch.getId(), dayStart, dayEnd, BookingStatus.OCCUPYING);
        List<BlockedTime> blocks = blockedTimeRepository.findOverlapping(pitch.getId(), dayStart, dayEnd);
        List<PricingRule> rules = pricingRuleRepository.findActiveRules();
        LocalDateTime earliest = LocalDateTime.now(clock).plusMinutes(policy.minLeadMinutes());
        boolean beyondHorizon = date.isAfter(LocalDate.now(clock).plusDays(policy.maxAdvanceDays()));

        List<TimeSlotDto> slots = new ArrayList<>();
        int step = policy.slotIntervalMinutes();
        for (LocalDateTime s = dayStart; !s.plusMinutes(step).isAfter(dayEnd); s = s.plusMinutes(step)) {
            LocalDateTime e = s.plusMinutes(step);
            String status;
            String reason = null;
            BlockedTime block = firstOverlap(blocks, s, e);
            if (s.isBefore(earliest) || beyondHorizon) {
                status = PAST;
                reason = beyondHorizon ? "Beyond the booking horizon" : "No longer bookable";
            } else if (overlapsAnyBooking(bookings, s, e)) {
                status = BOOKED;
            } else if (block != null) {
                status = BLOCKED;
                reason = block.getBlockType().name() + ": " + block.getReason();
            } else {
                status = AVAILABLE;
            }
            slots.add(new TimeSlotDto(s.toLocalTime(), e.toLocalTime(), status,
                    pricingService.hourlyRateAt(pitch, s, rules), reason));
        }
        String message = slots.stream().anyMatch(t -> AVAILABLE.equals(t.status()))
                ? null : "No available slots on this day";
        return new AvailabilityDto(pitch.getId(), date, true, w.open(), w.close(), slots, message);
    }

    public long countAvailableSlots(AvailabilityDto dto) {
        return dto.slots().stream().filter(s -> AVAILABLE.equals(s.status())).count();
    }

    /**
     * Validates every booking rule for the requested period. Throws an {@link ApiException}
     * describing the first rule that is violated. {@code excludeBookingId} lets a booking be
     * rescheduled without conflicting with itself. A rule violation is an expected outcome that
     * callers may catch, so it must not mark the surrounding transaction rollback-only.
     */
    @Transactional(readOnly = true, noRollbackFor = ApiException.class)
    public void validateBooking(Pitch pitch, LocalDateTime start, int durationMinutes, Long excludeBookingId) {
        BookingPolicy policy = settingsService.getPolicy();
        validateRules(pitch, start, durationMinutes, policy);
        checkConflicts(pitch.getId(), start, start.plusMinutes(durationMinutes), excludeBookingId);
    }

    /** All non-conflict rules: pitch status, duration, alignment, lead time, horizon and opening hours. */
    @Transactional(readOnly = true, noRollbackFor = ApiException.class)
    public void validateRules(Pitch pitch, LocalDateTime start, int durationMinutes, BookingPolicy policy) {
        if (!pitch.isActive()) {
            throw ApiException.rule("PITCH_INACTIVE", "This pitch is currently not accepting bookings");
        }
        int step = policy.slotIntervalMinutes();
        if (durationMinutes < policy.minDurationMinutes() || durationMinutes > policy.maxDurationMinutes()) {
            throw ApiException.badRequest("INVALID_DURATION", "Duration must be between "
                    + policy.minDurationMinutes() + " and " + policy.maxDurationMinutes() + " minutes");
        }
        if (durationMinutes % step != 0) {
            throw ApiException.badRequest("INVALID_DURATION", "Duration must be in steps of " + step + " minutes");
        }
        if (start.getMinute() % step != 0 || start.getSecond() != 0 || start.getNano() != 0) {
            throw ApiException.badRequest("INVALID_START_TIME", "Start time must align to " + step + "-minute slots");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (start.isBefore(now.plusMinutes(policy.minLeadMinutes()))) {
            throw ApiException.rule("BOOKING_IN_PAST",
                    "Bookings must start at least " + policy.minLeadMinutes() + " minutes from now");
        }
        if (start.toLocalDate().isAfter(now.toLocalDate().plusDays(policy.maxAdvanceDays()))) {
            throw ApiException.rule("BEYOND_HORIZON",
                    "Bookings can be made at most " + policy.maxAdvanceDays() + " days in advance");
        }
        OperatingWindow window = operatingWindow(pitch, start.toLocalDate())
                .orElseThrow(() -> ApiException.rule("FACILITY_CLOSED", "The facility is closed on the selected day"));
        LocalDateTime end = start.plusMinutes(durationMinutes);
        if (start.toLocalTime().isBefore(window.open()) || !end.toLocalDate().equals(start.toLocalDate())
                || end.toLocalTime().isAfter(window.close())) {
            throw ApiException.rule("OUTSIDE_OPERATING_HOURS", "The booking must be within operating hours ("
                    + window.open() + " - " + window.close() + ")");
        }
    }

    @Transactional(readOnly = true, noRollbackFor = ApiException.class)
    public void checkConflicts(Long pitchId, LocalDateTime start, LocalDateTime end, Long excludeBookingId) {
        List<Booking> overlapping = bookingRepository.findOverlapping(pitchId, start, end, BookingStatus.OCCUPYING);
        boolean clash = overlapping.stream().anyMatch(b -> excludeBookingId == null || !b.getId().equals(excludeBookingId));
        if (clash) {
            throw ApiException.conflict("SLOT_UNAVAILABLE",
                    "The selected time overlaps an existing reservation. Please choose another slot.");
        }
        List<BlockedTime> blocks = blockedTimeRepository.findOverlapping(pitchId, start, end);
        if (!blocks.isEmpty()) {
            BlockedTime b = blocks.get(0);
            throw ApiException.conflict("SLOT_BLOCKED", "The pitch is unavailable during the selected time ("
                    + b.getBlockType().name().toLowerCase() + ": " + b.getReason() + ")");
        }
    }

    public static boolean overlaps(LocalDateTime aStart, LocalDateTime aEnd, LocalDateTime bStart, LocalDateTime bEnd) {
        return aStart.isBefore(bEnd) && aEnd.isAfter(bStart);
    }

    private static boolean overlapsAnyBooking(List<Booking> bookings, LocalDateTime s, LocalDateTime e) {
        return bookings.stream().anyMatch(b -> overlaps(s, e, b.getStartTime(), b.getEndTime()));
    }

    private static BlockedTime firstOverlap(List<BlockedTime> blocks, LocalDateTime s, LocalDateTime e) {
        return blocks.stream().filter(b -> overlaps(s, e, b.getStartTime(), b.getEndTime())).findFirst().orElse(null);
    }

    private static LocalTime max(LocalTime a, LocalTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalTime min(LocalTime a, LocalTime b) {
        return a.isBefore(b) ? a : b;
    }
}
