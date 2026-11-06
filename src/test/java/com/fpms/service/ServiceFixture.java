package com.fpms.service;

import com.fpms.repository.BlockedTimeRepository;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.NotificationRepository;
import com.fpms.repository.PaymentRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.PricingRuleRepository;
import com.fpms.repository.UserRepository;
import com.fpms.repository.WorkingHoursRepository;
import com.fpms.security.PermissionService;

import java.time.DayOfWeek;
import java.util.Optional;

import static com.fpms.support.WhiteBox.CLOCK;
import static com.fpms.support.WhiteBox.hours;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Real service objects wired to Mockito repository mocks. The facility is open 08:00-23:00 every
 * day unless a test stubs {@link #hours} differently, and {@link #policy} can be replaced per test.
 */
final class ServiceFixture {

    final UserRepository users = mock(UserRepository.class);
    final CustomerProfileRepository profiles = mock(CustomerProfileRepository.class);
    final PitchRepository pitches = mock(PitchRepository.class);
    final BookingRepository bookings = mock(BookingRepository.class);
    final PaymentRepository payments = mock(PaymentRepository.class);
    final BlockedTimeRepository blocks = mock(BlockedTimeRepository.class);
    final PricingRuleRepository rules = mock(PricingRuleRepository.class);
    final WorkingHoursRepository hours = mock(WorkingHoursRepository.class);
    final NotificationRepository notifications = mock(NotificationRepository.class);
    final AuditService audit = mock(AuditService.class);
    final SettingsService settings = mock(SettingsService.class);
    final NotificationService notifier = mock(NotificationService.class);
    final ImageStorageService images = mock(ImageStorageService.class);
    final PermissionService permissions = new PermissionService();

    BookingPolicy policy = BookingPolicy.defaults();

    final PricingService pricing = new PricingService(rules, pitches, audit, CLOCK);
    final AvailabilityService availability = new AvailabilityService(hours, bookings, blocks, rules, pricing, settings, CLOCK);
    final PitchService pitchService = new PitchService(pitches, bookings, hours, availability, pricing, settings, images, audit, CLOCK);
    final BookingService bookingService = new BookingService(bookings, pitches, users, payments, availability, pricing,
            settings, notifier, audit, permissions, CLOCK);
    final ScheduleService schedule = new ScheduleService(hours, blocks, bookings, pitches, notifier, audit, permissions, CLOCK);
    final PaymentService paymentService = new PaymentService(payments, bookings, users, notifier, audit, permissions, CLOCK);
    final ReportService reports = new ReportService(bookings, pitches, users, availability, settings);

    ServiceFixture() {
        when(settings.getPolicy()).thenAnswer(i -> policy);
        when(hours.findByDayOfWeek(any())).thenAnswer(i -> Optional.of(hours(i.getArgument(0, DayOfWeek.class), true, "08:00", "23:00")));
    }
}
