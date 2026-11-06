package com.fpms.dto;

import com.fpms.domain.Facility;
import com.fpms.domain.PitchSize;
import com.fpms.domain.SurfaceType;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public final class PitchDtos {

    private PitchDtos() {
    }

    public record ImageDto(Long id, String url, String caption) {
    }

    public record PitchSummaryDto(Long id, String name, String location, PitchSize size, String sizeLabel,
                                  SurfaceType surface, int capacity, BigDecimal hourlyPrice,
                                  LocalTime openTime, LocalTime closeTime, boolean active,
                                  Set<Facility> facilities, String coverImage, String shortDescription,
                                  Integer availableSlots, Boolean availableForRequest) {
    }

    public record DayScheduleDto(DayOfWeek day, boolean open, LocalTime openTime, LocalTime closeTime) {
    }

    public record PitchDetailDto(Long id, String name, String description, String location, PitchSize size,
                                 String sizeLabel, SurfaceType surface, int capacity, BigDecimal hourlyPrice,
                                 LocalTime openTime, LocalTime closeTime, boolean active, Set<Facility> facilities,
                                 List<ImageDto> images, List<DayScheduleDto> weeklySchedule,
                                 List<AdminDtos.PricingRuleDto> pricingRules, BookingPolicyDto policy) {
    }

    public record PitchRequest(String name, String description, String location, PitchSize size,
                               SurfaceType surface, Integer capacity, BigDecimal hourlyPrice,
                               LocalTime openTime, LocalTime closeTime, Set<Facility> facilities, Boolean active) {
    }

    public record PitchFilter(String q, LocalDate date, LocalTime startTime, Integer duration,
                              BigDecimal minPrice, BigDecimal maxPrice, PitchSize size, SurfaceType surface,
                              boolean onlyAvailable) {
    }

    public record TimeSlotDto(LocalTime start, LocalTime end, String status, BigDecimal hourlyRate, String reason) {
    }

    public record AvailabilityDto(Long pitchId, LocalDate date, boolean open, LocalTime openTime,
                                  LocalTime closeTime, List<TimeSlotDto> slots, String message) {
    }

    public record BookingPolicyDto(int slotIntervalMinutes, int minDurationMinutes, int maxDurationMinutes,
                                   int maxAdvanceDays, int minLeadMinutes, int cancellationDeadlineHours,
                                   boolean autoConfirm, String currency) {
    }
}
