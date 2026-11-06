package com.fpms.service;

import com.fpms.domain.Role;
import com.fpms.domain.SystemSetting;
import com.fpms.dto.AdminDtos.SettingDto;
import com.fpms.exception.ApiException;
import com.fpms.repository.SystemSettingRepository;
import com.fpms.security.AppUserPrincipal;
import com.fpms.support.WhiteBox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for the administrator-editable booking policy (system settings). */
class SettingsServiceTest {

    private final SystemSettingRepository repository = mock(SystemSettingRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final SettingsService service = new SettingsService(repository, audit);
    private final AppUserPrincipal admin = WhiteBox.principal(Role.ADMIN);
    private final List<SystemSetting> stored = new ArrayList<>();

    @BeforeEach
    void setUp() {
        stored.add(new SystemSetting(SettingsService.SLOT_INTERVAL, "30", "Slot interval"));
        stored.add(new SystemSetting(SettingsService.MIN_DURATION, "60", "Minimum duration"));
        stored.add(new SystemSetting(SettingsService.MAX_DURATION, "180", "Maximum duration"));
        stored.add(new SystemSetting(SettingsService.MAX_ADVANCE, "30", "Advance days"));
        stored.add(new SystemSetting(SettingsService.MIN_LEAD, "30", "Lead minutes"));
        stored.add(new SystemSetting(SettingsService.CANCEL_HOURS, "24", "Cancellation hours"));
        stored.add(new SystemSetting(SettingsService.AUTO_CONFIRM, "false", "Auto confirm"));
        stored.add(new SystemSetting(SettingsService.CURRENCY, "JOD", "Currency"));
        stored.add(new SystemSetting("facility.name", "Golden Goal Sports Park", "Facility name"));
        when(repository.findAll()).thenReturn(stored);
        when(repository.findById(anyString())).thenAnswer(inv -> stored.stream()
                .filter(s -> s.getKey().equals(inv.getArgument(0))).findFirst());
    }

    private String value(String key) {
        return stored.stream().filter(s -> s.getKey().equals(key)).findFirst().orElseThrow().getValue();
    }

    private Map<String, String> errorsFor(Map<String, String> changes) {
        Map<String, String> merged = new HashMap<>(service.asMap());
        merged.putAll(changes);
        Map<String, String> errors = new LinkedHashMap<>();
        SettingsService.validateMerged(merged, changes.keySet(), errors);
        return errors;
    }

    @Test
    void policyIsReadFromStoredSettings() {
        stored.stream().filter(s -> s.getKey().equals(SettingsService.AUTO_CONFIRM)).findFirst().orElseThrow().setValue("true");
        BookingPolicy p = service.getPolicy();
        assertEquals(new BookingPolicy(30, 60, 180, 30, 30, 24, true, "JOD"), p);
    }

    @Test
    void policyFallsBackToDefaultsForMissingOrCorruptValues() {
        stored.clear();
        stored.add(new SystemSetting(SettingsService.MIN_DURATION, "not-a-number", null));
        assertEquals(BookingPolicy.defaults(), service.getPolicy());
    }

    @Test
    void listIsSortedAndMarksSlotIntervalReadOnly() {
        List<SettingDto> list = service.list();
        assertEquals(stored.size(), list.size());
        assertEquals(SettingsService.AUTO_CONFIRM, list.get(0).key());
        SettingDto interval = list.stream().filter(s -> s.key().equals(SettingsService.SLOT_INTERVAL)).findFirst().orElseThrow();
        assertFalse(interval.editable());
        assertTrue(list.stream().filter(s -> !s.key().equals(SettingsService.SLOT_INTERVAL)).allMatch(SettingDto::editable));
    }

    @Test
    void emptyOrNullUpdateIsRejected() {
        ApiException ex = assertThrows(ApiException.class, () -> service.update(Map.of(), admin));
        assertEquals("NO_CHANGES", ex.getCode());
        assertThrows(ApiException.class, () -> service.update(null, admin));
    }

    @Test
    void validUpdateIsSavedTrimmedAndAudited() {
        Map<String, String> changes = new LinkedHashMap<>();
        changes.put(SettingsService.MAX_ADVANCE, " 60 ");
        changes.put(SettingsService.AUTO_CONFIRM, "TRUE");
        changes.put("facility.name", "Golden Goal Arena");
        service.update(changes, admin);
        assertEquals("60", value(SettingsService.MAX_ADVANCE));
        assertEquals("TRUE", value(SettingsService.AUTO_CONFIRM));
        assertEquals("Golden Goal Arena", value("facility.name"));
        verify(audit).log(eq(admin), eq("SETTINGS_UPDATED"), eq("SystemSetting"), eq(null), any());
    }

    @Test
    void unknownAndReadOnlyKeysAreRejectedWithoutSaving() {
        Map<String, String> changes = new LinkedHashMap<>();
        changes.put("booking.unknown", "1");
        changes.put(SettingsService.SLOT_INTERVAL, "15");
        ApiException ex = assertThrows(ApiException.class, () -> service.update(changes, admin));
        assertEquals(Set.of("booking.unknown", SettingsService.SLOT_INTERVAL), ex.getFieldErrors().keySet());
        assertEquals("30", value(SettingsService.SLOT_INTERVAL));
        verify(audit, never()).log(any(), anyString(), anyString(), any(), anyString());
    }

    @Test
    void nullValueIsTreatedAsBlank() {
        Map<String, String> changes = new HashMap<>();
        changes.put("facility.name", null);
        ApiException ex = assertThrows(ApiException.class, () -> service.update(changes, admin));
        assertTrue(ex.getFieldErrors().containsKey("facility.name"));
    }

    @Test
    void numericRangesAreEnforcedAtBothBoundaries() {
        assertTrue(errorsFor(Map.of(SettingsService.MAX_ADVANCE, "1")).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.MAX_ADVANCE, "365")).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.MAX_ADVANCE, "0")).containsKey(SettingsService.MAX_ADVANCE));
        assertTrue(errorsFor(Map.of(SettingsService.MAX_ADVANCE, "366")).containsKey(SettingsService.MAX_ADVANCE));
        assertTrue(errorsFor(Map.of(SettingsService.MIN_LEAD, "0")).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.MIN_LEAD, "1441")).containsKey(SettingsService.MIN_LEAD));
        assertTrue(errorsFor(Map.of(SettingsService.CANCEL_HOURS, "168")).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.CANCEL_HOURS, "-1")).containsKey(SettingsService.CANCEL_HOURS));
        assertTrue(errorsFor(Map.of(SettingsService.CANCEL_HOURS, "abc")).containsKey(SettingsService.CANCEL_HOURS));
    }

    @Test
    void durationsMustBeAlignedOrderedAndWithinLimits() {
        assertTrue(errorsFor(Map.of(SettingsService.MIN_DURATION, "30")).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.MAX_DURATION, "480")).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.MIN_DURATION, "29")).containsKey(SettingsService.MIN_DURATION));
        assertTrue(errorsFor(Map.of(SettingsService.MAX_DURATION, "481")).containsKey(SettingsService.MAX_DURATION));
        assertEquals("Durations must be multiples of 30 minutes",
                errorsFor(Map.of(SettingsService.MIN_DURATION, "45")).get(SettingsService.MIN_DURATION));
        assertEquals("Durations must be multiples of 30 minutes",
                errorsFor(Map.of(SettingsService.MAX_DURATION, "75")).get(SettingsService.MIN_DURATION));
        assertEquals("Minimum duration cannot exceed maximum duration",
                errorsFor(Map.of(SettingsService.MIN_DURATION, "240")).get(SettingsService.MIN_DURATION));
    }

    @Test
    void autoConfirmAndFacilityValuesAreValidated() {
        assertTrue(errorsFor(Map.of(SettingsService.AUTO_CONFIRM, "false")).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.AUTO_CONFIRM, "yes")).containsKey(SettingsService.AUTO_CONFIRM));
        assertTrue(errorsFor(Map.of(SettingsService.CURRENCY, "")).containsKey(SettingsService.CURRENCY));
        assertTrue(errorsFor(Map.of(SettingsService.CURRENCY, "x".repeat(300))).isEmpty());
        assertTrue(errorsFor(Map.of(SettingsService.CURRENCY, "x".repeat(301))).containsKey(SettingsService.CURRENCY));
    }

    @Test
    void unchangedKeysAreNotRevalidated() {
        Map<String, String> merged = new HashMap<>(service.asMap());
        merged.put(SettingsService.MAX_ADVANCE, "9999");
        Map<String, String> errors = new LinkedHashMap<>();
        SettingsService.validateMerged(merged, Set.of(SettingsService.CURRENCY), errors);
        assertTrue(errors.isEmpty());
        assertEquals(Optional.empty(), repository.findById("missing"));
    }
}
