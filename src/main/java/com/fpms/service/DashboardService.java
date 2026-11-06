package com.fpms.service;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Role;
import com.fpms.dto.AdminDtos.DashboardDto;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.PaymentRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DashboardService {

    private final PitchRepository pitchRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final SettingsService settingsService;
    private final Clock clock;

    public DashboardService(PitchRepository pitchRepository, BookingRepository bookingRepository,
                            PaymentRepository paymentRepository, UserRepository userRepository,
                            SettingsService settingsService, Clock clock) {
        this.pitchRepository = pitchRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardDto dashboard() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        BookingPolicy policy = settingsService.getPolicy();
        List<BookingDto> todays = bookingRepository.findStartingBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay())
                .stream().map(b -> DtoMapper.booking(b, policy, now)).toList();
        List<BookingDto> recent = bookingRepository.findAll(PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "createdAt", "id")))
                .getContent().stream().map(b -> DtoMapper.booking(b, policy, now)).toList();
        return new DashboardDto(
                pitchRepository.count(),
                pitchRepository.countByActiveTrue(),
                bookingRepository.count(),
                bookingRepository.countByStartTimeGreaterThanEqualAndStartTimeLessThan(today.atStartOfDay(), today.plusDays(1).atStartOfDay()),
                bookingRepository.countByStatusInAndStartTimeAfter(BookingStatus.OPEN, now),
                bookingRepository.countByStatus(BookingStatus.PENDING),
                bookingRepository.countByStatus(BookingStatus.CONFIRMED),
                bookingRepository.countByStatus(BookingStatus.COMPLETED),
                bookingRepository.countByStatus(BookingStatus.CANCELLED),
                bookingRepository.countByStatus(BookingStatus.REJECTED),
                paymentRepository.countByStatus(PaymentStatus.PENDING_VERIFICATION),
                userRepository.countByRole(Role.CUSTOMER),
                paymentRepository.sumPaidRevenue(),
                policy.currency(),
                todays,
                recent);
    }
}
