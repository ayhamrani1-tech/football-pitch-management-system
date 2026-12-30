package com.fpms.web;

import com.fpms.domain.BookingStatus;
import com.fpms.domain.PaymentStatus;
import com.fpms.dto.AdminDtos.AnnouncementRequest;
import com.fpms.dto.AdminDtos.AuditLogDto;
import com.fpms.dto.AdminDtos.BlockRequest;
import com.fpms.dto.AdminDtos.BlockResultDto;
import com.fpms.dto.AdminDtos.BlockedTimeDto;
import com.fpms.dto.AdminDtos.CustomerDetailDto;
import com.fpms.dto.AdminDtos.CustomerSummaryDto;
import com.fpms.dto.AdminDtos.DashboardDto;
import com.fpms.dto.AdminDtos.EmployeeRequest;
import com.fpms.dto.AdminDtos.EmployeeUpdateRequest;
import com.fpms.dto.AdminDtos.EnabledRequest;
import com.fpms.dto.AdminDtos.PricingRuleDto;
import com.fpms.dto.AdminDtos.PricingRuleRequest;
import com.fpms.dto.AdminDtos.ScheduleEventDto;
import com.fpms.dto.AdminDtos.SettingDto;
import com.fpms.dto.AdminDtos.SettingsUpdateRequest;
import com.fpms.dto.AdminDtos.WorkingHoursDto;
import com.fpms.dto.AuthDtos.UserDto;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.dto.BookingDtos.ConfirmPaymentRequest;
import com.fpms.dto.BookingDtos.PageDto;
import com.fpms.dto.BookingDtos.PaymentDto;
import com.fpms.dto.BookingDtos.RescheduleRequest;
import com.fpms.dto.BookingDtos.StatusChangeRequest;
import com.fpms.dto.PitchDtos.ImageDto;
import com.fpms.dto.PitchDtos.PitchDetailDto;
import com.fpms.dto.PitchDtos.PitchRequest;
import com.fpms.dto.PitchDtos.PitchSummaryDto;
import com.fpms.dto.ReportDtos.Granularity;
import com.fpms.dto.ReportDtos.ReportDto;
import com.fpms.exception.ApiException;
import com.fpms.security.AppUserPrincipal;
import com.fpms.service.AuditService;
import com.fpms.service.BookingService;
import com.fpms.service.DashboardService;
import com.fpms.service.NotificationService;
import com.fpms.service.PaymentService;
import com.fpms.service.PitchService;
import com.fpms.service.PricingService;
import com.fpms.service.ReportService;
import com.fpms.service.ScheduleService;
import com.fpms.service.SettingsService;
import com.fpms.service.UserAdminService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Administration API. The whole /api/admin/** tree requires ADMIN or EMPLOYEE (see SecurityConfig);
 * each endpoint additionally requires ADMIN or a specific employee permission.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final String ADMIN = "hasRole('ADMIN')";

    private final DashboardService dashboardService;
    private final PitchService pitchService;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final ScheduleService scheduleService;
    private final PricingService pricingService;
    private final UserAdminService userAdminService;
    private final ReportService reportService;
    private final SettingsService settingsService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public AdminController(DashboardService dashboardService, PitchService pitchService, BookingService bookingService,
                           PaymentService paymentService, ScheduleService scheduleService, PricingService pricingService,
                           UserAdminService userAdminService, ReportService reportService, SettingsService settingsService,
                           NotificationService notificationService, AuditService auditService) {
        this.dashboardService = dashboardService;
        this.pitchService = pitchService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.scheduleService = scheduleService;
        this.pricingService = pricingService;
        this.userAdminService = userAdminService;
        this.reportService = reportService;
        this.settingsService = settingsService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    // ---------------------------------------------------------------- dashboard

    @GetMapping("/dashboard")
    @PreAuthorize("@perm.check(authentication, 'VIEW_BOOKINGS')")
    public DashboardDto dashboard() {
        return dashboardService.dashboard();
    }

    // ---------------------------------------------------------------- pitches (readable by staff, changes admin only)

    @GetMapping("/pitches")
    public List<PitchSummaryDto> pitches() {
        return pitchService.listAll();
    }

    @GetMapping("/pitches/{id}")
    public PitchDetailDto pitch(@PathVariable Long id) {
        return pitchService.details(id, true);
    }

    @PostMapping("/pitches")
    @PreAuthorize(ADMIN)
    public ResponseEntity<PitchDetailDto> createPitch(@RequestBody PitchRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pitchService.create(req, me));
    }

    @PutMapping("/pitches/{id}")
    @PreAuthorize(ADMIN)
    public PitchDetailDto updatePitch(@PathVariable Long id, @RequestBody PitchRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return pitchService.update(id, req, me);
    }

    @PatchMapping("/pitches/{id}/status")
    @PreAuthorize(ADMIN)
    public PitchDetailDto setPitchStatus(@PathVariable Long id, @RequestBody EnabledRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return pitchService.setActive(id, requireFlag(req), me);
    }

    @DeleteMapping("/pitches/{id}")
    @PreAuthorize(ADMIN)
    public ResponseEntity<Void> deletePitch(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me) {
        pitchService.delete(id, me);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/pitches/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(ADMIN)
    public ResponseEntity<ImageDto> uploadImage(@PathVariable Long id, @RequestPart("file") MultipartFile file,
                                                @RequestParam(required = false) String caption,
                                                @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pitchService.addImage(id, file, caption, me));
    }

    @DeleteMapping("/pitches/{id}/images/{imageId}")
    @PreAuthorize(ADMIN)
    public ResponseEntity<Void> deleteImage(@PathVariable Long id, @PathVariable Long imageId,
                                            @AuthenticationPrincipal AppUserPrincipal me) {
        pitchService.deleteImage(id, imageId, me);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- bookings

    @GetMapping("/bookings")
    @PreAuthorize("@perm.check(authentication, 'VIEW_BOOKINGS')")
    public PageDto<BookingDto> bookings(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                        @RequestParam(required = false) Long pitchId,
                                        @RequestParam(required = false) BookingStatus status,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return bookingService.search(q, from, to, pitchId, status, page, size);
    }

    @GetMapping("/bookings/{id}")
    @PreAuthorize("@perm.check(authentication, 'VIEW_BOOKINGS')")
    public BookingDto booking(@PathVariable Long id) {
        return bookingService.get(id);
    }

    @PostMapping("/bookings/{id}/confirm")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_BOOKINGS')")
    public BookingDto confirm(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me) {
        return bookingService.confirm(id, me);
    }

    @PostMapping("/bookings/{id}/reject")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_BOOKINGS')")
    public BookingDto reject(@PathVariable Long id, @RequestBody(required = false) StatusChangeRequest req,
                             @AuthenticationPrincipal AppUserPrincipal me) {
        return bookingService.reject(id, req == null ? null : req.reason(), me);
    }

    @PostMapping("/bookings/{id}/cancel")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_BOOKINGS')")
    public BookingDto cancel(@PathVariable Long id, @RequestBody(required = false) StatusChangeRequest req,
                             @AuthenticationPrincipal AppUserPrincipal me) {
        return bookingService.cancelByStaff(id, req == null ? null : req.reason(), me);
    }

    @PostMapping("/bookings/{id}/complete")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_BOOKINGS')")
    public BookingDto complete(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me) {
        return bookingService.complete(id, me);
    }

    @PostMapping("/bookings/{id}/reschedule")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_BOOKINGS')")
    public BookingDto reschedule(@PathVariable Long id, @RequestBody RescheduleRequest req,
                                 @AuthenticationPrincipal AppUserPrincipal me) {
        return bookingService.reschedule(id, req, me);
    }

    // ---------------------------------------------------------------- payments

    @GetMapping("/payments")
    @PreAuthorize("@perm.check(authentication, 'CONFIRM_PAYMENTS')")
    public List<PaymentDto> payments(@RequestParam(required = false) PaymentStatus status) {
        return paymentService.list(status);
    }

    @PostMapping("/payments/{id}/confirm")
    @PreAuthorize("@perm.check(authentication, 'CONFIRM_PAYMENTS')")
    public PaymentDto confirmPayment(@PathVariable Long id, @RequestBody(required = false) ConfirmPaymentRequest req,
                                     @AuthenticationPrincipal AppUserPrincipal me) {
        return paymentService.confirm(id, req == null ? null : req.method(), req == null ? null : req.note(), me);
    }

    @PostMapping("/payments/{id}/refund")
    @PreAuthorize("@perm.check(authentication, 'CONFIRM_PAYMENTS')")
    public PaymentDto refund(@PathVariable Long id, @RequestBody(required = false) StatusChangeRequest req,
                             @AuthenticationPrincipal AppUserPrincipal me) {
        return paymentService.refund(id, req == null ? null : req.reason(), me);
    }

    // ---------------------------------------------------------------- schedule

    @GetMapping("/schedule")
    @PreAuthorize("@perm.check(authentication, 'VIEW_SCHEDULE')")
    public List<ScheduleEventDto> schedule(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                           @RequestParam(required = false) Long pitchId) {
        return scheduleService.events(from, to, pitchId);
    }

    @GetMapping("/working-hours")
    @PreAuthorize("@perm.check(authentication, 'VIEW_SCHEDULE')")
    public List<WorkingHoursDto> workingHours() {
        return scheduleService.workingHours();
    }

    @PutMapping("/working-hours")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_SCHEDULE')")
    public List<WorkingHoursDto> updateWorkingHours(@RequestBody List<WorkingHoursDto> req, @AuthenticationPrincipal AppUserPrincipal me) {
        return scheduleService.updateWorkingHours(req, me);
    }

    @GetMapping("/blocked-times")
    @PreAuthorize("@perm.check(authentication, 'VIEW_SCHEDULE')")
    public List<BlockedTimeDto> blocks(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return scheduleService.blocks(from, to);
    }

    @PostMapping("/blocked-times")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_SCHEDULE')")
    public ResponseEntity<BlockResultDto> createBlock(@RequestBody BlockRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleService.createBlock(req, me));
    }

    @DeleteMapping("/blocked-times/{id}")
    @PreAuthorize("@perm.check(authentication, 'MANAGE_SCHEDULE')")
    public ResponseEntity<Void> deleteBlock(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me) {
        scheduleService.deleteBlock(id, me);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- customers

    @GetMapping("/customers")
    @PreAuthorize("@perm.check(authentication, 'VIEW_CUSTOMERS')")
    public List<CustomerSummaryDto> customers(@RequestParam(required = false) String q, @AuthenticationPrincipal AppUserPrincipal me) {
        return userAdminService.customers(q, me);
    }

    @GetMapping("/customers/{id}")
    @PreAuthorize("@perm.check(authentication, 'VIEW_CUSTOMERS')")
    public CustomerDetailDto customer(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me) {
        return userAdminService.customer(id, me);
    }

    @PatchMapping("/customers/{id}/status")
    @PreAuthorize(ADMIN)
    public UserDto setCustomerStatus(@PathVariable Long id, @RequestBody EnabledRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return userAdminService.setCustomerEnabled(id, requireFlag(req), me);
    }

    // ---------------------------------------------------------------- employees (admin only)

    @GetMapping("/employees")
    @PreAuthorize(ADMIN)
    public List<UserDto> employees() {
        return userAdminService.staff();
    }

    @PostMapping("/employees")
    @PreAuthorize(ADMIN)
    public ResponseEntity<UserDto> createEmployee(@RequestBody EmployeeRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userAdminService.createEmployee(req, me));
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize(ADMIN)
    public UserDto updateEmployee(@PathVariable Long id, @RequestBody EmployeeUpdateRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return userAdminService.updateEmployee(id, req, me);
    }

    @PatchMapping("/employees/{id}/status")
    @PreAuthorize(ADMIN)
    public UserDto setEmployeeStatus(@PathVariable Long id, @RequestBody EnabledRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return userAdminService.setStaffEnabled(id, requireFlag(req), me);
    }

    // ---------------------------------------------------------------- pricing (admin only)

    @GetMapping("/pricing-rules")
    @PreAuthorize(ADMIN)
    public List<PricingRuleDto> pricingRules() {
        return pricingService.listRules();
    }

    @PostMapping("/pricing-rules")
    @PreAuthorize(ADMIN)
    public ResponseEntity<PricingRuleDto> createRule(@RequestBody PricingRuleRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pricingService.createRule(req, me));
    }

    @PutMapping("/pricing-rules/{id}")
    @PreAuthorize(ADMIN)
    public PricingRuleDto updateRule(@PathVariable Long id, @RequestBody PricingRuleRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return pricingService.updateRule(id, req, me);
    }

    @DeleteMapping("/pricing-rules/{id}")
    @PreAuthorize(ADMIN)
    public ResponseEntity<Void> deleteRule(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal me) {
        pricingService.deleteRule(id, me);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- reports

    @GetMapping("/reports")
    @PreAuthorize("@perm.check(authentication, 'VIEW_REPORTS')")
    public ReportDto report(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                            @RequestParam(defaultValue = "DAILY") Granularity granularity) {
        return reportService.generate(from, to, granularity);
    }

    @GetMapping(value = "/reports/export.csv", produces = "text/csv")
    @PreAuthorize("@perm.check(authentication, 'VIEW_REPORTS')")
    public ResponseEntity<byte[]> exportCsv(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] body = reportService.exportCsv(from, to).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bookings-" + from + "-to-" + to + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    // ---------------------------------------------------------------- settings, announcements, audit

    @GetMapping("/settings")
    @PreAuthorize(ADMIN)
    public List<SettingDto> settings() {
        return settingsService.list();
    }

    @PutMapping("/settings")
    @PreAuthorize(ADMIN)
    public List<SettingDto> updateSettings(@RequestBody SettingsUpdateRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return settingsService.update(req == null ? null : req.values(), me);
    }

    @PostMapping("/announcements")
    @PreAuthorize(ADMIN)
    public Map<String, Integer> announce(@RequestBody AnnouncementRequest req, @AuthenticationPrincipal AppUserPrincipal me) {
        return Map.of("recipients", notificationService.announce(me, req == null ? null : req.title(), req == null ? null : req.message()));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize(ADMIN)
    public List<AuditLogDto> auditLogs() {
        return auditService.recent();
    }

    private static boolean requireFlag(EnabledRequest req) {
        if (req == null || req.enabled() == null) {
            throw ApiException.validation(Map.of("enabled", "The enabled flag is required"));
        }
        return req.enabled();
    }
}
