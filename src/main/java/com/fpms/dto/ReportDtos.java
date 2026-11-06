package com.fpms.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() {
    }

    public enum Granularity { DAILY, WEEKLY, MONTHLY }

    public record PeriodRow(String period, long total, long pending, long confirmed, long completed,
                            long cancelled, long rejected, BigDecimal revenue) {
    }

    public record PitchRow(Long pitchId, String pitchName, long bookings, double bookedHours, BigDecimal revenue) {
    }

    public record UtilizationRow(Long pitchId, String pitchName, double bookedHours, double availableHours,
                                 double utilizationPercent) {
    }

    public record CustomerRow(Long customerId, String customerName, String email, long bookings,
                              long cancellations, BigDecimal totalPaid, LocalDateTime lastBooking) {
    }

    public record Totals(long totalBookings, long effectiveBookings, long completed, long cancelled, long rejected,
                         double cancellationRatePercent, BigDecimal revenue, double bookedHours,
                         long newCustomers, long activeCustomers) {
    }

    public record ReportDto(LocalDate from, LocalDate to, Granularity granularity, String currency, Totals totals,
                            List<PeriodRow> trend, List<PitchRow> topPitches, List<UtilizationRow> utilization,
                            List<CustomerRow> customerActivity) {
    }
}
