package com.fpms.dto;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentMethod;
import com.fpms.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record CreateBookingRequest(Long pitchId, LocalDate date, LocalTime startTime, Integer durationMinutes,
                                       String notes) {
    }

    public record PriceQuoteDto(Long pitchId, LocalDateTime start, LocalDateTime end, int durationMinutes,
                                BigDecimal baseHourlyPrice, BigDecimal baseAmount, BigDecimal adjustmentAmount,
                                BigDecimal totalPrice, List<String> appliedRules, String currency,
                                boolean available, String message) {
    }

    public record PaymentDto(Long id, String bookingReference, BigDecimal amount, PaymentMethod method,
                             PaymentStatus status, LocalDateTime paidAt, String confirmedBy, String note,
                             LocalDateTime createdAt, String pitchName, String customerName,
                             LocalDateTime bookingStart, BookingStatus bookingStatus) {
    }

    public record BookingDto(Long id, String reference, Long pitchId, String pitchName, String pitchLocation,
                             Long customerId, String customerName, String customerEmail, String customerPhone,
                             LocalDateTime startTime, LocalDateTime endTime, int durationMinutes,
                             BigDecimal totalPrice, BookingStatus status, String notes, String statusReason,
                             PaymentDto payment, boolean cancellable, LocalDateTime cancellationDeadline,
                             LocalDateTime createdAt) {
    }

    public record CancelRequest(String reason) {
    }

    public record StatusChangeRequest(String reason) {
    }

    public record RescheduleRequest(LocalDate date, LocalTime startTime, Integer durationMinutes) {
    }

    public record ManualPaymentRequest(String note) {
    }

    public record ConfirmPaymentRequest(PaymentMethod method, String note) {
    }

    public record PageDto<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    }
}
