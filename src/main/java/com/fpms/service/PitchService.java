package com.fpms.service;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.Pitch;
import com.fpms.domain.PitchImage;
import com.fpms.domain.PitchSize;
import com.fpms.domain.WorkingHours;
import com.fpms.dto.PitchDtos.AvailabilityDto;
import com.fpms.dto.PitchDtos.DayScheduleDto;
import com.fpms.dto.PitchDtos.ImageDto;
import com.fpms.dto.PitchDtos.PitchDetailDto;
import com.fpms.dto.PitchDtos.PitchFilter;
import com.fpms.dto.PitchDtos.PitchRequest;
import com.fpms.dto.PitchDtos.PitchSummaryDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.WorkingHoursRepository;
import com.fpms.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PitchService {

    public static final BigDecimal MIN_PRICE = new BigDecimal("10.00");
    public static final BigDecimal MAX_PRICE = new BigDecimal("1000.00");
    public static final int NAME_MIN = 3;
    public static final int NAME_MAX = 100;
    public static final int DESCRIPTION_MIN = 10;
    public static final int DESCRIPTION_MAX = 2000;
    public static final int LOCATION_MIN = 3;
    public static final int LOCATION_MAX = 200;
    public static final int MAX_IMAGES = 8;

    private final PitchRepository pitchRepository;
    private final BookingRepository bookingRepository;
    private final WorkingHoursRepository workingHoursRepository;
    private final AvailabilityService availabilityService;
    private final PricingService pricingService;
    private final SettingsService settingsService;
    private final ImageStorageService imageStorageService;
    private final AuditService auditService;
    private final Clock clock;

    public PitchService(PitchRepository pitchRepository, BookingRepository bookingRepository,
                        WorkingHoursRepository workingHoursRepository, AvailabilityService availabilityService,
                        PricingService pricingService, SettingsService settingsService,
                        ImageStorageService imageStorageService, AuditService auditService, Clock clock) {
        this.pitchRepository = pitchRepository;
        this.bookingRepository = bookingRepository;
        this.workingHoursRepository = workingHoursRepository;
        this.availabilityService = availabilityService;
        this.pricingService = pricingService;
        this.settingsService = settingsService;
        this.imageStorageService = imageStorageService;
        this.auditService = auditService;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ public browsing

    @Transactional(readOnly = true)
    public List<PitchSummaryDto> browse(PitchFilter filter) {
        PitchFilter f = filter == null ? new PitchFilter(null, null, null, null, null, null, null, null, false) : filter;
        validateFilter(f);
        List<PitchSummaryDto> result = new ArrayList<>();
        for (Pitch pitch : pitchRepository.findByActiveTrueOrderByNameAsc()) {
            if (!matchesFilter(pitch, f)) {
                continue;
            }
            Integer slots = null;
            Boolean requestAvailable = null;
            if (f.date() != null) {
                AvailabilityDto availability = availabilityService.availability(pitch, f.date());
                slots = (int) availabilityService.countAvailableSlots(availability);
                if (f.startTime() != null) {
                    requestAvailable = isRequestedSlotFree(pitch, f.date().atTime(f.startTime()),
                            f.duration() == null ? settingsService.getPolicy().minDurationMinutes() : f.duration());
                }
            }
            boolean available = requestAvailable != null ? requestAvailable : slots == null || slots > 0;
            if (f.onlyAvailable() && !available) {
                continue;
            }
            result.add(DtoMapper.pitchSummary(pitch, slots, requestAvailable));
        }
        return result;
    }

    private boolean isRequestedSlotFree(Pitch pitch, LocalDateTime start, int duration) {
        try {
            availabilityService.validateBooking(pitch, start, duration, null);
            return true;
        } catch (ApiException ex) {
            return false;
        }
    }

    static void validateFilter(PitchFilter f) {
        if (f.minPrice() != null && f.minPrice().signum() < 0) {
            throw ApiException.validation(Map.of("minPrice", "Minimum price cannot be negative"));
        }
        if (f.maxPrice() != null && f.maxPrice().signum() < 0) {
            throw ApiException.validation(Map.of("maxPrice", "Maximum price cannot be negative"));
        }
        if (f.minPrice() != null && f.maxPrice() != null && f.minPrice().compareTo(f.maxPrice()) > 0) {
            throw ApiException.validation(Map.of("minPrice", "Minimum price cannot exceed maximum price"));
        }
        if (f.startTime() != null && f.date() == null) {
            throw ApiException.validation(Map.of("date", "Choose a date when filtering by time"));
        }
        if (f.duration() != null && (f.duration() <= 0 || f.duration() > 480)) {
            throw ApiException.validation(Map.of("duration", "Duration must be between 1 and 480 minutes"));
        }
        if (f.duration() != null && f.startTime() == null) {
            throw ApiException.validation(Map.of("startTime", "Choose a start time when filtering by duration"));
        }
    }

    /** Static (non time-dependent) filter criteria: text, size, surface and price range. */
    public static boolean matchesFilter(Pitch pitch, PitchFilter f) {
        if (f.q() != null && !f.q().isBlank()) {
            String q = f.q().trim().toLowerCase(Locale.ROOT);
            boolean text = pitch.getName().toLowerCase(Locale.ROOT).contains(q)
                    || pitch.getLocation().toLowerCase(Locale.ROOT).contains(q)
                    || pitch.getDescription().toLowerCase(Locale.ROOT).contains(q);
            if (!text) {
                return false;
            }
        }
        if (f.size() != null && pitch.getSize() != f.size()) {
            return false;
        }
        if (f.surface() != null && pitch.getSurface() != f.surface()) {
            return false;
        }
        if (f.minPrice() != null && pitch.getHourlyPrice().compareTo(f.minPrice()) < 0) {
            return false;
        }
        return f.maxPrice() == null || pitch.getHourlyPrice().compareTo(f.maxPrice()) <= 0;
    }

    @Transactional(readOnly = true)
    public PitchDetailDto details(Long id, boolean includeInactive) {
        Pitch p = pitchRepository.findById(id).orElseThrow(() -> ApiException.notFound("Pitch not found"));
        if (!p.isActive() && !includeInactive) {
            throw ApiException.notFound("Pitch not found");
        }
        List<DayScheduleDto> week = workingHoursRepository.findAll().stream()
                .sorted(Comparator.comparing(WorkingHours::getDayOfWeek))
                .map(w -> {
                    LocalTime open = p.getOpenTime().isAfter(w.getOpenTime()) ? p.getOpenTime() : w.getOpenTime();
                    LocalTime close = p.getCloseTime().isBefore(w.getCloseTime()) ? p.getCloseTime() : w.getCloseTime();
                    boolean isOpen = w.isOpen() && close.isAfter(open);
                    return new DayScheduleDto(w.getDayOfWeek(), isOpen, isOpen ? open : null, isOpen ? close : null);
                })
                .toList();
        return new PitchDetailDto(p.getId(), p.getName(), p.getDescription(), p.getLocation(), p.getSize(),
                p.getSize().getLabel(), p.getSurface(), p.getCapacity(), p.getHourlyPrice(), p.getOpenTime(),
                p.getCloseTime(), p.isActive(), p.getFacilities(), DtoMapper.images(p), week,
                pricingService.rulesForPitch(p.getId()), settingsService.getPolicy().toDto());
    }

    @Transactional(readOnly = true)
    public AvailabilityDto availability(Long pitchId, LocalDate date) {
        if (date == null) {
            throw ApiException.validation(Map.of("date", "Date is required"));
        }
        Pitch p = pitchRepository.findById(pitchId).filter(Pitch::isActive)
                .orElseThrow(() -> ApiException.notFound("Pitch not found"));
        return availabilityService.availability(p, date);
    }

    // ------------------------------------------------------------------ administration

    @Transactional(readOnly = true)
    public List<PitchSummaryDto> listAll() {
        return pitchRepository.findAllByOrderByNameAsc().stream().map(p -> DtoMapper.pitchSummary(p, null, null)).toList();
    }

    @Transactional
    public PitchDetailDto create(PitchRequest req, AppUserPrincipal actor) {
        Map<String, String> errors = validate(req);
        if (req != null && req.name() != null && pitchRepository.existsByNameIgnoreCase(req.name().trim())) {
            errors.putIfAbsent("name", "A pitch with this name already exists");
        }
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        Pitch p = new Pitch();
        LocalDateTime now = LocalDateTime.now(clock);
        p.setCreatedAt(now);
        apply(p, req, now);
        pitchRepository.save(p);
        auditService.log(actor, "PITCH_CREATED", "Pitch", p.getId(), p.getName());
        return details(p.getId(), true);
    }

    @Transactional
    public PitchDetailDto update(Long id, PitchRequest req, AppUserPrincipal actor) {
        Pitch p = pitchRepository.findById(id).orElseThrow(() -> ApiException.notFound("Pitch not found"));
        Map<String, String> errors = validate(req);
        if (req != null && req.name() != null && pitchRepository.existsByNameIgnoreCaseAndIdNot(req.name().trim(), id)) {
            errors.putIfAbsent("name", "A pitch with this name already exists");
        }
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        apply(p, req, LocalDateTime.now(clock));
        auditService.log(actor, "PITCH_UPDATED", "Pitch", id, p.getName());
        return details(id, true);
    }

    @Transactional
    public PitchDetailDto setActive(Long id, boolean active, AppUserPrincipal actor) {
        Pitch p = pitchRepository.findById(id).orElseThrow(() -> ApiException.notFound("Pitch not found"));
        p.setActive(active);
        p.setUpdatedAt(LocalDateTime.now(clock));
        auditService.log(actor, active ? "PITCH_ACTIVATED" : "PITCH_DEACTIVATED", "Pitch", id, p.getName());
        return details(id, true);
    }

    /**
     * Deletes a pitch. Refused while the pitch has upcoming reservations, and refused when it has
     * booking history (which must be preserved for reports) - deactivate it instead.
     */
    @Transactional
    public void delete(Long id, AppUserPrincipal actor) {
        Pitch p = pitchRepository.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Pitch not found"));
        LocalDateTime now = LocalDateTime.now(clock);
        if (bookingRepository.existsByPitchIdAndStatusInAndEndTimeAfter(id, BookingStatus.OPEN, now)) {
            throw ApiException.conflict("PITCH_HAS_UPCOMING_BOOKINGS",
                    "This pitch has upcoming reservations. Cancel or complete them before deleting.");
        }
        if (bookingRepository.existsByPitchId(id)) {
            throw ApiException.conflict("PITCH_HAS_HISTORY",
                    "This pitch has booking history that must be kept for reports. Deactivate it instead.");
        }
        p.getImages().forEach(img -> imageStorageService.deleteIfLocal(img.getUrl()));
        pitchRepository.delete(p);
        auditService.log(actor, "PITCH_DELETED", "Pitch", id, p.getName());
    }

    @Transactional
    public ImageDto addImage(Long pitchId, MultipartFile file, String caption, AppUserPrincipal actor) {
        Pitch p = pitchRepository.findById(pitchId).orElseThrow(() -> ApiException.notFound("Pitch not found"));
        if (p.getImages().size() >= MAX_IMAGES) {
            throw ApiException.rule("TOO_MANY_IMAGES", "A pitch can have at most " + MAX_IMAGES + " images");
        }
        if (caption != null && caption.length() > 150) {
            throw ApiException.validation(Map.of("caption", "Caption must not exceed 150 characters"));
        }
        String url = imageStorageService.store(file);
        PitchImage img = new PitchImage(p, url, caption == null || caption.isBlank() ? null : caption.trim(),
                p.getImages().size(), LocalDateTime.now(clock));
        p.getImages().add(img);
        pitchRepository.saveAndFlush(p);
        auditService.log(actor, "PITCH_IMAGE_ADDED", "Pitch", pitchId, url);
        return DtoMapper.image(img);
    }

    @Transactional
    public void deleteImage(Long pitchId, Long imageId, AppUserPrincipal actor) {
        Pitch p = pitchRepository.findById(pitchId).orElseThrow(() -> ApiException.notFound("Pitch not found"));
        PitchImage img = p.getImages().stream().filter(i -> i.getId().equals(imageId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Image not found"));
        p.getImages().remove(img);
        imageStorageService.deleteIfLocal(img.getUrl());
        auditService.log(actor, "PITCH_IMAGE_DELETED", "Pitch", pitchId, img.getUrl());
    }

    private void apply(Pitch p, PitchRequest req, LocalDateTime now) {
        p.setName(req.name().trim());
        p.setDescription(req.description().trim());
        p.setLocation(req.location().trim());
        p.setSize(req.size());
        p.setSurface(req.surface());
        p.setCapacity(req.capacity());
        p.setHourlyPrice(req.hourlyPrice().setScale(2, RoundingMode.HALF_UP));
        p.setOpenTime(req.openTime());
        p.setCloseTime(req.closeTime());
        p.setFacilities(req.facilities() == null ? new HashSet<>() : new HashSet<>(req.facilities()));
        if (req.active() != null) {
            p.setActive(req.active());
        }
        p.setUpdatedAt(now);
    }

    /** Validates a pitch form; returns field errors (empty when valid). */
    public static Map<String, String> validate(PitchRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req == null) {
            errors.put("request", "Request body is required");
            return errors;
        }
        checkLength(errors, "name", req.name(), NAME_MIN, NAME_MAX, "Name");
        checkLength(errors, "description", req.description(), DESCRIPTION_MIN, DESCRIPTION_MAX, "Description");
        checkLength(errors, "location", req.location(), LOCATION_MIN, LOCATION_MAX, "Location");
        if (req.size() == null) {
            errors.put("size", "Pitch size is required");
        }
        if (req.surface() == null) {
            errors.put("surface", "Surface type is required");
        }
        if (req.capacity() == null) {
            errors.put("capacity", "Capacity is required");
        } else if (req.size() != null
                && (req.capacity() < req.size().getMinPlayers() || req.capacity() > PitchSize.MAX_CAPACITY)) {
            errors.put("capacity", "Capacity for a " + req.size().getLabel() + " pitch must be between "
                    + req.size().getMinPlayers() + " and " + PitchSize.MAX_CAPACITY + " players");
        }
        if (req.hourlyPrice() == null) {
            errors.put("hourlyPrice", "Hourly price is required");
        } else if (req.hourlyPrice().compareTo(MIN_PRICE) < 0 || req.hourlyPrice().compareTo(MAX_PRICE) > 0) {
            errors.put("hourlyPrice", "Hourly price must be between " + MIN_PRICE + " and " + MAX_PRICE);
        } else if (req.hourlyPrice().stripTrailingZeros().scale() > 2) {
            errors.put("hourlyPrice", "Hourly price can have at most 2 decimal places");
        }
        if (req.openTime() == null || req.closeTime() == null) {
            errors.put("openTime", "Opening and closing times are required");
        } else if (!ScheduleService.isAligned(req.openTime()) || !ScheduleService.isAligned(req.closeTime())) {
            errors.put("openTime", "Times must be on the hour or half hour");
        } else if (!req.closeTime().isAfter(req.openTime())) {
            errors.put("closeTime", "Closing time must be after opening time");
        } else if (Duration.between(req.openTime(), req.closeTime()).toMinutes() < 60) {
            errors.put("closeTime", "The pitch must be open for at least 60 minutes");
        }
        return errors;
    }

    private static void checkLength(Map<String, String> errors, String field, String value, int min, int max, String label) {
        int len = value == null ? 0 : value.trim().length();
        if (len < min || len > max) {
            errors.put(field, label + " must be between " + min + " and " + max + " characters");
        }
    }
}
