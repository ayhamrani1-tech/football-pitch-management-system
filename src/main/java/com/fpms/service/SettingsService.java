package com.fpms.service;

import com.fpms.domain.SystemSetting;
import com.fpms.dto.AdminDtos.SettingDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.SystemSettingRepository;
import com.fpms.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SettingsService {

    public static final String SLOT_INTERVAL = "booking.slot-interval-minutes";
    public static final String MIN_DURATION = "booking.min-duration-minutes";
    public static final String MAX_DURATION = "booking.max-duration-minutes";
    public static final String MAX_ADVANCE = "booking.max-advance-days";
    public static final String MIN_LEAD = "booking.min-lead-minutes";
    public static final String CANCEL_HOURS = "booking.cancellation-deadline-hours";
    public static final String AUTO_CONFIRM = "booking.auto-confirm";
    public static final String CURRENCY = "facility.currency";

    /** The slot interval drives the pricing segment size and existing data, so it is read-only. */
    private static final Set<String> READ_ONLY = Set.of(SLOT_INTERVAL);

    private final SystemSettingRepository repository;
    private final AuditService auditService;

    public SettingsService(SystemSettingRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public BookingPolicy getPolicy() {
        Map<String, String> v = asMap();
        BookingPolicy d = BookingPolicy.defaults();
        return new BookingPolicy(
                intValue(v, SLOT_INTERVAL, d.slotIntervalMinutes()),
                intValue(v, MIN_DURATION, d.minDurationMinutes()),
                intValue(v, MAX_DURATION, d.maxDurationMinutes()),
                intValue(v, MAX_ADVANCE, d.maxAdvanceDays()),
                intValue(v, MIN_LEAD, d.minLeadMinutes()),
                intValue(v, CANCEL_HOURS, d.cancellationDeadlineHours()),
                Boolean.parseBoolean(v.getOrDefault(AUTO_CONFIRM, String.valueOf(d.autoConfirm()))),
                v.getOrDefault(CURRENCY, d.currency()));
    }

    @Transactional(readOnly = true)
    public Map<String, String> asMap() {
        Map<String, String> map = new LinkedHashMap<>();
        repository.findAll().forEach(s -> map.put(s.getKey(), s.getValue()));
        return map;
    }

    @Transactional(readOnly = true)
    public List<SettingDto> list() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(SystemSetting::getKey))
                .map(s -> new SettingDto(s.getKey(), s.getValue(), s.getDescription(), !READ_ONLY.contains(s.getKey())))
                .toList();
    }

    @Transactional
    public List<SettingDto> update(Map<String, String> values, AppUserPrincipal actor) {
        if (values == null || values.isEmpty()) {
            throw ApiException.badRequest("NO_CHANGES", "No settings were provided");
        }
        Map<String, String> merged = asMap();
        Map<String, String> errors = new LinkedHashMap<>();
        values.forEach((key, raw) -> {
            if (!merged.containsKey(key)) {
                errors.put(key, "Unknown setting");
            } else if (READ_ONLY.contains(key)) {
                errors.put(key, "This setting is read-only");
            } else {
                merged.put(key, raw == null ? "" : raw.trim());
            }
        });
        validateMerged(merged, values.keySet(), errors);
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
        values.keySet().forEach(key -> repository.findById(key).ifPresent(s -> s.setValue(merged.get(key))));
        auditService.log(actor, "SETTINGS_UPDATED", "SystemSetting", null, "Updated: " + String.join(", ", values.keySet()));
        return list();
    }

    static void validateMerged(Map<String, String> m, Set<String> changed, Map<String, String> errors) {
        int interval = parseOr(m.get(SLOT_INTERVAL), 30);
        checkRange(m, changed, errors, MAX_ADVANCE, 1, 365);
        checkRange(m, changed, errors, MIN_LEAD, 0, 1440);
        checkRange(m, changed, errors, CANCEL_HOURS, 0, 168);
        checkRange(m, changed, errors, MIN_DURATION, interval, 480);
        checkRange(m, changed, errors, MAX_DURATION, interval, 480);
        if (changed.contains(AUTO_CONFIRM)) {
            String v = m.get(AUTO_CONFIRM);
            if (!"true".equalsIgnoreCase(v) && !"false".equalsIgnoreCase(v)) {
                errors.put(AUTO_CONFIRM, "Must be true or false");
            }
        }
        changed.stream().filter(k -> k.startsWith("facility.")).forEach(k -> {
            String v = m.get(k);
            if (v == null || v.isBlank() || v.length() > 300) {
                errors.put(k, "Value must be between 1 and 300 characters");
            }
        });
        if (errors.containsKey(MIN_DURATION) || errors.containsKey(MAX_DURATION)) {
            return;
        }
        int min = parseOr(m.get(MIN_DURATION), 60);
        int max = parseOr(m.get(MAX_DURATION), 180);
        if (min % interval != 0 || max % interval != 0) {
            errors.put(MIN_DURATION, "Durations must be multiples of " + interval + " minutes");
        } else if (min > max) {
            errors.put(MIN_DURATION, "Minimum duration cannot exceed maximum duration");
        }
    }

    private static void checkRange(Map<String, String> m, Set<String> changed, Map<String, String> errors,
                                   String key, int min, int max) {
        if (!changed.contains(key)) {
            return;
        }
        Integer value = tryParse(m.get(key));
        if (value == null || value < min || value > max) {
            errors.put(key, "Must be a whole number between " + min + " and " + max);
        }
    }

    private static int intValue(Map<String, String> v, String key, int fallback) {
        return parseOr(v.get(key), fallback);
    }

    private static int parseOr(String value, int fallback) {
        Integer parsed = tryParse(value);
        return parsed == null ? fallback : parsed;
    }

    private static Integer tryParse(String value) {
        try {
            return value == null ? null : Integer.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
