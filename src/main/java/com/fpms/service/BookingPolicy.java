package com.fpms.service;

import com.fpms.dto.PitchDtos.BookingPolicyDto;

/** Effective booking rules loaded from system settings. */
public record BookingPolicy(int slotIntervalMinutes, int minDurationMinutes, int maxDurationMinutes,
                            int maxAdvanceDays, int minLeadMinutes, int cancellationDeadlineHours,
                            boolean autoConfirm, String currency) {

    public static BookingPolicy defaults() {
        return new BookingPolicy(30, 60, 180, 30, 30, 24, false, "JOD");
    }

    public BookingPolicyDto toDto() {
        return new BookingPolicyDto(slotIntervalMinutes, minDurationMinutes, maxDurationMinutes, maxAdvanceDays,
                minLeadMinutes, cancellationDeadlineHours, autoConfirm, currency);
    }
}
