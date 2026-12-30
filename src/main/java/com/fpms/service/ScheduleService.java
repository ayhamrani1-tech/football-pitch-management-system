package com.fpms.service;

import com.fpms.domain.BlockType;
import com.fpms.domain.BlockedTime;
import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.WorkingHours;
import com.fpms.dto.AdminDtos.BlockRequest;
import com.fpms.dto.AdminDtos.BlockResultDto;
import com.fpms.dto.AdminDtos.BlockedTimeDto;
import com.fpms.dto.AdminDtos.ScheduleEventDto;
import com.fpms.dto.AdminDtos.WorkingHoursDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.BlockedTimeRepository;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.WorkingHoursRepository;
import com.fpms.security.AppUserPrincipal;
import com.fpms.security.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ScheduleService {

    public static final int REASON_MIN = 3;
    public static final int REASON_MAX = 300;
    public static final int MAX_BLOCK_DAYS = 31;
    public static final int MIN_OPEN_MINUTES = 60;
    public static final int MAX_SCHEDULE_RANGE_DAYS = 62;

    private final WorkingHoursRepository workingHoursRepository;
    private final BlockedTimeRepository blockedTimeRepository;
    private final BookingRepository bookingRepository;
    private final PitchRepository pitchRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final PermissionService permissionService;
    private final Clock clock;

    public ScheduleService(WorkingHoursRepository workingHoursRepository, BlockedTimeRepository blockedTimeRepository,
                           BookingRepository bookingRepository, PitchRepository pitchRepository,
                           NotificationService notificationService, AuditService auditService,
                           PermissionService permissionService, Clock clock) {
        this.workingHoursRepository = workingHoursRepository;
        this.blockedTimeRepository = blockedTimeRepository;
        this.bookingRepository = bookingRepository;
        this.pitchRepository = pitchRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.permissionService = permissionService;
        this.clock = clock;
    }

    // ------------------------------------------------------------ working hours

    @Transactional(readOnly = true)
    public List<WorkingHoursDto> workingHours() {
        return workingHoursRepository.findAll().stream()
                .sorted(Comparator.comparing(WorkingHours::getDayOfWeek))
                .map(w -> new WorkingHoursDto(w.getDayOfWeek(), w.isOpen(), w.getOpenTime(), w.getCloseTime()))
                .toList();
    }

    @Transactional
    public List<WorkingHoursDto> updateWorkingHours(List<WorkingHoursDto> request, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_SCHEDULE);
        Map<String, String> errors = validateWorkingHours(request);
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        for (WorkingHoursDto dto : request) {
            WorkingHours wh = workingHoursRepository.findByDayOfWeek(dto.day())
                    .orElseGet(() -> new WorkingHours(dto.day(), true, dto.openTime(), dto.closeTime()));
            wh.setOpen(dto.open());
            wh.setOpenTime(dto.openTime());
            wh.setCloseTime(dto.closeTime());
            workingHoursRepository.save(wh);
        }
        auditService.log(actor, "WORKING_HOURS_UPDATED", "WorkingHours", null, request.size() + " day(s) updated");
        return workingHours();
    }

    static Map<String, String> validateWorkingHours(List<WorkingHoursDto> request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request == null || request.isEmpty()) {
            errors.put("days", "At least one day must be provided");
            return errors;
        }
        Set<DayOfWeek> seen = EnumSet.noneOf(DayOfWeek.class);
        for (WorkingHoursDto d : request) {
            if (d == null || d.day() == null) {
                errors.put("day", "Day of week is required");
                continue;
            }
            String key = d.day().name();
            if (!seen.add(d.day())) {
                errors.put(key, "Day listed more than once");
            } else if (d.openTime() == null || d.closeTime() == null) {
                errors.put(key, "Opening and closing times are required");
            } else if (!isAligned(d.openTime()) || !isAligned(d.closeTime())) {
                errors.put(key, "Times must be on the hour or half hour");
            } else if (!d.closeTime().isAfter(d.openTime())) {
                errors.put(key, "Closing time must be after opening time");
            } else if (Duration.between(d.openTime(), d.closeTime()).toMinutes() < MIN_OPEN_MINUTES) {
                errors.put(key, "Open days must be open for at least " + MIN_OPEN_MINUTES + " minutes");
            }
        }
        return errors;
    }

    static boolean isAligned(LocalTime t) {
        return t.getSecond() == 0 && t.getNano() == 0 && t.getMinute() % 30 == 0;
    }

    // ------------------------------------------------------------ blocked time & maintenance

    @Transactional(readOnly = true)
    public List<BlockedTimeDto> blocks(LocalDate from, LocalDate to) {
        LocalDate f = from == null ? LocalDate.now(clock).minusDays(7) : from;
        LocalDate t = to == null ? f.plusDays(60) : to;
        return blockedTimeRepository.findInRange(f.atStartOfDay(), t.plusDays(1).atStartOfDay()).stream()
                .map(ScheduleService::toDto).toList();
    }

    /**
     * Creates a maintenance period / blocked time / holiday. If active bookings overlap the period
     * the request is rejected unless {@code cancelConflicting} is true, in which case those
     * bookings are cancelled and the customers notified.
     */
    @Transactional
    public BlockResultDto createBlock(BlockRequest req, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_SCHEDULE);
        LocalDateTime now = LocalDateTime.now(clock);
        Map<String, String> errors = validateBlock(req, now);
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        Pitch pitch = null;
        List<Pitch> affectedPitches;
        if (req.pitchId() != null) {
            pitch = pitchRepository.findByIdForUpdate(req.pitchId()).orElseThrow(() -> ApiException.notFound("Pitch not found"));
            affectedPitches = List.of(pitch);
        } else {
            // Share the booking lock for every affected pitch; a stable order prevents block-to-block deadlocks.
            affectedPitches = pitchRepository.lockAllInIdOrder();
        }
        List<Booking> conflicts = new ArrayList<>();
        for (Pitch p : affectedPitches) {
            conflicts.addAll(bookingRepository.findOverlapping(p.getId(), req.start(), req.end(), BookingStatus.OPEN));
        }
        if (!conflicts.isEmpty() && !req.cancelConflicting()) {
            String refs = String.join(", ", conflicts.stream().map(Booking::getReference).toList());
            throw ApiException.conflict("BLOCK_CONFLICTS_WITH_BOOKINGS",
                    conflicts.size() + " active booking(s) overlap this period: " + refs
                            + ". Choose another period or confirm cancelling them.");
        }
        List<String> cancelled = new ArrayList<>();
        for (Booking b : conflicts) {
            b.setStatus(BookingStatus.CANCELLED);
            b.setStatusReason("Cancelled due to " + req.type().name().toLowerCase() + ": " + req.reason().trim());
            b.setUpdatedAt(now);
            cancelled.add(b.getReference());
            notificationService.notify(b.getCustomer().getId(), NotificationType.BOOKING_CANCELLED,
                    "Booking cancelled - pitch unavailable",
                    "We are sorry: your reservation " + b.getReference() + " at " + b.getPitch().getName()
                            + " was cancelled because the pitch is unavailable (" + req.reason().trim() + ").",
                    b.getReference());
        }
        BlockedTime block = new BlockedTime();
        block.setPitch(pitch);
        block.setBlockType(req.type());
        block.setStartTime(req.start());
        block.setEndTime(req.end());
        block.setReason(req.reason().trim());
        block.setCreatedBy(actor.id());
        block.setCreatedAt(now);
        blockedTimeRepository.save(block);
        auditService.log(actor, "BLOCK_CREATED", "BlockedTime", block.getId(),
                req.type() + " " + req.start() + " - " + req.end() + (cancelled.isEmpty() ? "" : " cancelled " + cancelled));
        return new BlockResultDto(toDto(block), cancelled);
    }

    static Map<String, String> validateBlock(BlockRequest req, LocalDateTime now) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req == null) {
            errors.put("request", "Request body is required");
            return errors;
        }
        if (req.type() == null) {
            errors.put("type", "Block type is required");
        }
        String reason = req.reason() == null ? "" : req.reason().trim();
        if (reason.length() < REASON_MIN || reason.length() > REASON_MAX) {
            errors.put("reason", "Reason must be between " + REASON_MIN + " and " + REASON_MAX + " characters");
        }
        if (req.start() == null || req.end() == null) {
            errors.put("start", "Start and end date-times are required");
            return errors;
        }
        if (!req.end().isAfter(req.start())) {
            errors.put("end", "End must be after start");
        } else if (!req.end().isAfter(now)) {
            errors.put("end", "The blocked period must end in the future");
        } else if (Duration.between(req.start(), req.end()).compareTo(Duration.ofDays(MAX_BLOCK_DAYS)) > 0) {
            errors.put("end", "A single block cannot exceed " + MAX_BLOCK_DAYS + " days");
        }
        if (req.type() == BlockType.HOLIDAY && req.pitchId() != null) {
            errors.put("pitchId", "Holidays apply to the whole facility; leave the pitch empty");
        }
        return errors;
    }

    @Transactional
    public void deleteBlock(Long id, AppUserPrincipal actor) {
        permissionService.require(actor, Permission.MANAGE_SCHEDULE);
        BlockedTime block = blockedTimeRepository.findById(id).orElseThrow(() -> ApiException.notFound("Blocked period not found"));
        blockedTimeRepository.delete(block);
        auditService.log(actor, "BLOCK_DELETED", "BlockedTime", id, block.getBlockType() + " " + block.getReason());
    }

    // ------------------------------------------------------------ calendar

    @Transactional(readOnly = true)
    public List<ScheduleEventDto> events(LocalDate from, LocalDate to, Long pitchId) {
        if (from == null || to == null) {
            throw ApiException.validation(Map.of("from", "Both from and to dates are required"));
        }
        if (to.isBefore(from)) {
            throw ApiException.validation(Map.of("to", "The end date must not be before the start date"));
        }
        if (to.toEpochDay() - from.toEpochDay() > MAX_SCHEDULE_RANGE_DAYS) {
            throw ApiException.validation(Map.of("to", "The range cannot exceed " + MAX_SCHEDULE_RANGE_DAYS + " days"));
        }
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();
        List<ScheduleEventDto> events = new ArrayList<>();
        bookingRepository.findStartingBetween(start, end).stream()
                .filter(b -> pitchId == null || b.getPitch().getId().equals(pitchId))
                .forEach(b -> events.add(new ScheduleEventDto("BOOKING", b.getId(), b.getPitch().getId(),
                        b.getPitch().getName(), b.getStartTime(), b.getEndTime(), b.getCustomer().getFullName(),
                        b.getStatus().name(), b.getReference())));
        blockedTimeRepository.findInRange(start, end).stream()
                .filter(b -> pitchId == null || b.getPitch() == null || b.getPitch().getId().equals(pitchId))
                .forEach(b -> events.add(new ScheduleEventDto("BLOCK", b.getId(),
                        b.getPitch() == null ? null : b.getPitch().getId(),
                        b.getPitch() == null ? "All pitches" : b.getPitch().getName(),
                        b.getStartTime(), b.getEndTime(), b.getReason(), b.getBlockType().name(), null)));
        events.sort(Comparator.comparing(ScheduleEventDto::start));
        return events;
    }

    static BlockedTimeDto toDto(BlockedTime b) {
        return new BlockedTimeDto(b.getId(), b.getPitch() == null ? null : b.getPitch().getId(),
                b.getPitch() == null ? "All pitches" : b.getPitch().getName(), b.getBlockType(),
                b.getStartTime(), b.getEndTime(), b.getReason(), b.getCreatedAt());
    }
}
