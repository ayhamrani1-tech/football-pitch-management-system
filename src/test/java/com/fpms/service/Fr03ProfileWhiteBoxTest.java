package com.fpms.service;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.CustomerProfile;
import com.fpms.domain.Pitch;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.AuthDtos.ChangePasswordRequest;
import com.fpms.dto.AuthDtos.ProfileDto;
import com.fpms.dto.AuthDtos.UpdateProfileRequest;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.NotificationRepository;
import com.fpms.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.CLOCK;
import static com.fpms.support.WhiteBox.NOW;
import static com.fpms.support.WhiteBox.booking;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.pitch;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-03 Profile management - white-box tests of ProfileService. */
class Fr03ProfileWhiteBoxTest {

    private static final String FR = "FR-03";
    private static final LocalDate TODAY = NOW.toLocalDate();
    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4);
    private static final String HASH = ENCODER.encode("Secret123");

    private CustomerProfileRepository profiles;
    private BookingRepository bookings;
    private NotificationRepository notifications;
    private ProfileService service;
    private User account;

    @BeforeEach
    void setUp() {
        UserRepository users = mock(UserRepository.class);
        profiles = mock(CustomerProfileRepository.class);
        bookings = mock(BookingRepository.class);
        notifications = mock(NotificationRepository.class);
        service = new ProfileService(users, profiles, bookings, notifications, ENCODER, mock(AuditService.class), CLOCK);
        account = user(4, Role.CUSTOMER);
        account.setPasswordHash(HASH);
        when(users.findById(4L)).thenReturn(Optional.of(account));
    }

    private static UpdateProfileRequest form(String city, LocalDate dob, String position) {
        return new UpdateProfileRequest("Ahmad Nasser", "0791110001", city, dob, position);
    }

    private static ChangePasswordRequest pw(String current, String next, String confirm) {
        return new ChangePasswordRequest(current, next, confirm);
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_nullForm() {
        check(FR, STATEMENT, "SC-03-01", "validateProfile: req == null statement", "req = null",
                "returns errors [request]", () -> ProfileService.validateProfile(null, TODAY));
    }

    @Test
    void sc02_everyFieldInvalid() {
        check(FR, STATEMENT, "SC-03-02", "validateProfile: every error statement executed",
                "name '', phone 'x', city 61 chars, position 31 chars, dob tomorrow",
                "returns errors [city, dateOfBirth, fullName, phone, preferredPosition]",
                () -> ProfileService.validateProfile(new UpdateProfileRequest("", "x", "c".repeat(61), TODAY.plusDays(1),
                        "p".repeat(31)), TODAY));
    }

    @Test
    void sc03_updateSuccess() {
        CustomerProfile cp = new CustomerProfile(account);
        when(profiles.findById(4L)).thenReturn(Optional.of(cp));
        check(FR, STATEMENT, "SC-03-03", "update: success statements (user + profile saved, audit, reload)",
                "name 'Ahmad Nasser', phone '0791110001', city ' Amman ', dob 2000-01-01, position 'Midfielder'",
                "returns Ahmad Nasser 0791110001 Amman 2000-01-01 Midfielder", () -> {
                    ProfileDto d = service.update(4L, form(" Amman ", LocalDate.of(2000, 1, 1), "Midfielder"));
                    verify(profiles).save(cp);
                    return d.user().fullName() + " " + d.user().phone() + " " + d.city() + " " + d.dateOfBirth() + " "
                            + d.preferredPosition();
                });
    }

    @Test
    void sc04_updateRejected() {
        check(FR, STATEMENT, "SC-03-04", "update: validation-failure statement", "fullName 'A'",
                "throws 400 VALIDATION_FAILED [fullName]",
                () -> service.update(4L, new UpdateProfileRequest("A", "0791110001", null, null, null)));
    }

    @Test
    void sc05_getProfileCounts() {
        Pitch p = pitch(1, "25.00", "08:00", "23:00");
        when(profiles.findById(4L)).thenReturn(Optional.of(new CustomerProfile(account)));
        when(bookings.findByCustomerId(4L)).thenReturn(List.of(
                booking(1, account, p, NOW.plusDays(1), 60, BookingStatus.CONFIRMED),
                booking(2, account, p, NOW.minusDays(2), 60, BookingStatus.COMPLETED),
                booking(3, account, p, NOW.plusDays(2), 60, BookingStatus.CANCELLED)));
        when(notifications.countByUserIdAndReadFalse(4L)).thenReturn(2L);
        check(FR, STATEMENT, "SC-03-05", "get: statistics statements (total, upcoming, unread)",
                "3 bookings (1 upcoming confirmed), 2 unread", "returns total=3 upcoming=1 unread=2", () -> {
                    ProfileDto d = service.get(4L);
                    return "total=" + d.totalBookings() + " upcoming=" + d.upcomingBookings() + " unread=" + d.unreadNotifications();
                });
    }

    @Test
    void sc06_changePasswordSuccess() {
        check(FR, STATEMENT, "SC-03-06", "changePassword: success statements (new hash stored)",
                "Secret123 -> NewSecret456 (confirmed)", "returns new password active=true", () -> {
                    service.changePassword(4L, pw("Secret123", "NewSecret456", "NewSecret456"));
                    return "new password active=" + ENCODER.matches("NewSecret456", account.getPasswordHash());
                });
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_optionalFieldsAbsent() {
        check(FR, BRANCH, "BC-03-01", "validateProfile: city/position/dob == null -> all optional checks skipped",
                "city null, dob null, position null", "returns no errors",
                () -> ProfileService.validateProfile(form(null, null, null), TODAY));
    }

    @Test
    void bc02_cityAtLimit() {
        check(FR, BRANCH, "BC-03-02", "validateProfile: city length > 60 -> FALSE", "city 60 chars",
                "returns no errors", () -> ProfileService.validateProfile(form("c".repeat(60), null, null), TODAY));
    }

    @Test
    void bc03_cityOverLimit() {
        check(FR, BRANCH, "BC-03-03", "validateProfile: city length > 60 -> TRUE", "city 61 chars",
                "returns errors [city]", () -> ProfileService.validateProfile(form("c".repeat(61), null, null), TODAY));
    }

    @Test
    void bc04_positionOverLimit() {
        check(FR, BRANCH, "BC-03-04", "validateProfile: position length > 30 -> TRUE", "position 31 chars",
                "returns errors [preferredPosition]",
                () -> ProfileService.validateProfile(form(null, null, "p".repeat(31)), TODAY));
    }

    @Test
    void bc05_dobFuture() {
        check(FR, BRANCH, "BC-03-05", "validateProfile: dob.isAfter(today) -> TRUE", "dob 2026-11-10",
                "returns errors [dateOfBirth]", () -> ProfileService.validateProfile(form(null, TODAY.plusDays(1), null), TODAY));
    }

    @Test
    void bc06_ageBelowMin() {
        check(FR, BRANCH, "BC-03-06", "validateProfile: age < 10 -> TRUE", "dob 2016-11-10 (age 9)",
                "returns errors [dateOfBirth]",
                () -> ProfileService.validateProfile(form(null, LocalDate.of(2016, 11, 10), null), TODAY));
    }

    @Test
    void bc07_ageAboveMax() {
        check(FR, BRANCH, "BC-03-07", "validateProfile: age > 100 -> TRUE", "dob 1925-11-09 (age 101)",
                "returns errors [dateOfBirth]",
                () -> ProfileService.validateProfile(form(null, LocalDate.of(1925, 11, 9), null), TODAY));
    }

    @Test
    void bc08_ageWithinRange() {
        check(FR, BRANCH, "BC-03-08", "validateProfile: dob present and all age conditions FALSE", "dob 2016-11-09 (age 10)",
                "returns no errors",
                () -> ProfileService.validateProfile(form(null, LocalDate.of(2016, 11, 9), null), TODAY));
    }

    @Test
    void bc09_updateCreatesMissingProfile() {
        check(FR, BRANCH, "BC-03-09", "update: profile not found -> orElseGet creates it; blank city -> null",
                "no stored profile, city '  '", "returns profile saved city=null", () -> {
                    ArgumentCaptor<CustomerProfile> saved = ArgumentCaptor.forClass(CustomerProfile.class);
                    service.update(4L, form("  ", null, null));
                    verify(profiles).save(saved.capture());
                    return "profile saved city=" + saved.getValue().getCity();
                });
    }

    @Test
    void bc10_currentPasswordMissing() {
        check(FR, BRANCH, "BC-03-10", "changePassword: req == null -> TRUE", "req = null",
                "throws 400 VALIDATION_FAILED [currentPassword]", () -> {
                    service.changePassword(4L, null);
                    return "changed";
                });
    }

    @Test
    void bc11_currentPasswordEmpty() {
        check(FR, BRANCH, "BC-03-11", "changePassword: currentPassword.isEmpty() -> TRUE", "current ''",
                "throws 400 VALIDATION_FAILED [currentPassword]", () -> {
                    service.changePassword(4L, pw("", "NewSecret456", "NewSecret456"));
                    return "changed";
                });
    }

    @Test
    void bc12_currentPasswordWrong() {
        check(FR, BRANCH, "BC-03-12", "changePassword: encoder.matches -> FALSE", "current 'Wrong1234'",
                "throws 400 VALIDATION_FAILED [currentPassword]", () -> {
                    service.changePassword(4L, pw("Wrong1234", "NewSecret456", "NewSecret456"));
                    return "changed";
                });
    }

    @Test
    void bc13_newPasswordWeak() {
        check(FR, BRANCH, "BC-03-13", "changePassword: validatePassword(new) != null -> TRUE", "new 'short1'",
                "throws 400 VALIDATION_FAILED [newPassword]", () -> {
                    service.changePassword(4L, pw("Secret123", "short1", "short1"));
                    return "changed";
                });
    }

    @Test
    void bc14_newEqualsCurrent() {
        check(FR, BRANCH, "BC-03-14", "changePassword: new.equals(current) -> TRUE", "new 'Secret123'",
                "throws 400 VALIDATION_FAILED [newPassword]", () -> {
                    service.changePassword(4L, pw("Secret123", "Secret123", "Secret123"));
                    return "changed";
                });
    }

    @Test
    void bc15_confirmationMismatch() {
        check(FR, BRANCH, "BC-03-15", "changePassword: new.equals(confirm) -> FALSE", "new 'NewSecret456', confirm 'NewSecret457'",
                "throws 400 VALIDATION_FAILED [confirmPassword]", () -> {
                    service.changePassword(4L, pw("Secret123", "NewSecret456", "NewSecret457"));
                    return "changed";
                });
    }

    @Test
    void bc16_getWithoutProfile() {
        check(FR, BRANCH, "BC-03-16", "get: profile == null -> city/dob/position null", "user without profile row",
                "returns city=null dob=null position=null", () -> {
                    ProfileDto d = service.get(4L);
                    return "city=" + d.city() + " dob=" + d.dateOfBirth() + " position=" + d.preferredPosition();
                });
    }

    @Test
    void bc17_unknownUser() {
        check(FR, BRANCH, "BC-03-17", "findUser: user not found -> NOT_FOUND", "userId 99", "throws 404 NOT_FOUND",
                () -> service.get(99L));
    }
}
