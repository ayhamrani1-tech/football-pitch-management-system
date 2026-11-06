package com.fpms.web;

import com.fpms.dto.AdminDtos.NotificationDto;
import com.fpms.dto.AuthDtos.ChangePasswordRequest;
import com.fpms.dto.AuthDtos.ProfileDto;
import com.fpms.dto.AuthDtos.UpdateProfileRequest;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.dto.BookingDtos.CancelRequest;
import com.fpms.dto.BookingDtos.CreateBookingRequest;
import com.fpms.dto.BookingDtos.ManualPaymentRequest;
import com.fpms.dto.BookingDtos.PaymentDto;
import com.fpms.security.AppUserPrincipal;
import com.fpms.service.BookingService;
import com.fpms.service.NotificationService;
import com.fpms.service.PaymentService;
import com.fpms.service.ProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Endpoints for the logged-in user's own data. */
@RestController
public class CustomerController {

    private final ProfileService profileService;
    private final BookingService bookingService;
    private final NotificationService notificationService;
    private final PaymentService paymentService;

    public CustomerController(ProfileService profileService, BookingService bookingService,
                              NotificationService notificationService, PaymentService paymentService) {
        this.profileService = profileService;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
        this.paymentService = paymentService;
    }

    @GetMapping("/api/profile")
    public ProfileDto profile(@AuthenticationPrincipal AppUserPrincipal me) {
        return profileService.get(me.id());
    }

    @PutMapping("/api/profile")
    public ProfileDto updateProfile(@AuthenticationPrincipal AppUserPrincipal me, @RequestBody UpdateProfileRequest req) {
        return profileService.update(me.id(), req);
    }

    @PutMapping("/api/profile/password")
    public ResponseEntity<Map<String, String>> changePassword(@AuthenticationPrincipal AppUserPrincipal me,
                                                              @RequestBody ChangePasswordRequest req) {
        profileService.changePassword(me.id(), req);
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    @PostMapping("/api/bookings")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BookingDto> createBooking(@AuthenticationPrincipal AppUserPrincipal me,
                                                    @RequestBody CreateBookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(me.id(), req));
    }

    @GetMapping("/api/bookings/my")
    public List<BookingDto> myBookings(@AuthenticationPrincipal AppUserPrincipal me,
                                       @RequestParam(defaultValue = "ALL") BookingService.Scope scope) {
        return bookingService.myBookings(me.id(), scope);
    }

    @GetMapping("/api/bookings/{reference}")
    public BookingDto myBooking(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable String reference) {
        return bookingService.myBooking(me.id(), reference);
    }

    @PostMapping("/api/bookings/{reference}/cancel")
    public BookingDto cancel(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable String reference,
                             @RequestBody(required = false) CancelRequest req) {
        return bookingService.cancelByCustomer(me.id(), reference, req == null ? null : req.reason());
    }

    @PostMapping("/api/bookings/{reference}/payment")
    public PaymentDto reportPayment(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable String reference,
                                    @RequestBody ManualPaymentRequest req) {
        return paymentService.submitManualPayment(me.id(), reference, req == null ? null : req.note());
    }

    @GetMapping("/api/notifications")
    public List<NotificationDto> notifications(@AuthenticationPrincipal AppUserPrincipal me) {
        return notificationService.list(me.id());
    }

    @GetMapping("/api/notifications/unread-count")
    public Map<String, Long> unread(@AuthenticationPrincipal AppUserPrincipal me) {
        return Map.of("count", notificationService.unreadCount(me.id()));
    }

    @PostMapping("/api/notifications/{id}/read")
    public NotificationDto markRead(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id) {
        return notificationService.markRead(me.id(), id);
    }

    @PostMapping("/api/notifications/read-all")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal AppUserPrincipal me) {
        return Map.of("updated", notificationService.markAllRead(me.id()));
    }
}
