package com.fpms.dto;

import com.fpms.domain.BlockType;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Permission;
import com.fpms.domain.PricingRuleType;
import com.fpms.domain.Role;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record DashboardDto(long totalPitches, long activePitches, long totalBookings, long todaysBookings,
                               long upcomingBookings, long pendingBookings, long confirmedBookings,
                               long completedBookings, long cancelledBookings, long rejectedBookings,
                               long paymentsAwaitingVerification, long totalCustomers, BigDecimal revenue, String currency,
                               List<BookingDtos.BookingDto> todaysSchedule,
                               List<BookingDtos.BookingDto> recentBookings) {
    }

    public record WorkingHoursDto(DayOfWeek day, boolean open, LocalTime openTime, LocalTime closeTime) {
    }

    public record BlockedTimeDto(Long id, Long pitchId, String pitchName, BlockType type, LocalDateTime start,
                                 LocalDateTime end, String reason, LocalDateTime createdAt) {
    }

    public record BlockRequest(Long pitchId, BlockType type, LocalDateTime start, LocalDateTime end,
                               String reason, boolean cancelConflicting) {
    }

    public record BlockResultDto(BlockedTimeDto block, List<String> cancelledBookings) {
    }

    public record ScheduleEventDto(String kind, Long id, Long pitchId, String pitchName, LocalDateTime start,
                                   LocalDateTime end, String title, String status, String reference) {
    }

    public record CustomerSummaryDto(Long id, String fullName, String email, String phone, boolean enabled,
                                     LocalDateTime createdAt, long totalBookings, LocalDateTime lastBooking) {
    }

    public record CustomerDetailDto(AuthDtos.UserDto user, String city, LocalDate dateOfBirth,
                                    String preferredPosition, long totalBookings, long completedBookings,
                                    long cancelledBookings, BigDecimal totalPaid,
                                    List<BookingDtos.BookingDto> bookings) {
    }

    public record EmployeeRequest(String fullName, String email, String phone, String password, Role role,
                                  String jobTitle, Set<Permission> permissions) {
    }

    public record EmployeeUpdateRequest(String fullName, String phone, Role role, String jobTitle,
                                        Set<Permission> permissions) {
    }

    public record EnabledRequest(Boolean enabled) {
    }

    public record PricingRuleDto(Long id, String name, PricingRuleType type, Long pitchId, String pitchName,
                                 Set<DayOfWeek> days, LocalTime startTime, LocalTime endTime,
                                 LocalDate validFrom, LocalDate validTo, BigDecimal percentChange, boolean active) {
    }

    public record PricingRuleRequest(String name, PricingRuleType type, Long pitchId, Set<DayOfWeek> days,
                                     LocalTime startTime, LocalTime endTime, LocalDate validFrom,
                                     LocalDate validTo, BigDecimal percentChange, Boolean active) {
    }

    public record AnnouncementRequest(String title, String message) {
    }

    public record NotificationDto(Long id, NotificationType type, String title, String message, boolean read,
                                  String bookingReference, LocalDateTime createdAt) {
    }

    public record AuditLogDto(Long id, String actorEmail, String action, String entityType, String entityId,
                              String details, LocalDateTime createdAt) {
    }

    public record SettingDto(String key, String value, String description, boolean editable) {
    }

    public record SettingsUpdateRequest(Map<String, String> values) {
    }
}
