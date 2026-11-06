package com.fpms.service;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.Payment;
import com.fpms.domain.Pitch;
import com.fpms.domain.PitchImage;
import com.fpms.domain.PricingRule;
import com.fpms.domain.User;
import com.fpms.dto.AdminDtos.PricingRuleDto;
import com.fpms.dto.AuthDtos.UserDto;
import com.fpms.dto.BookingDtos.BookingDto;
import com.fpms.dto.BookingDtos.PaymentDto;
import com.fpms.dto.PitchDtos.ImageDto;
import com.fpms.dto.PitchDtos.PitchSummaryDto;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

/** Entity to DTO conversions. Must be called inside a transaction (lazy associations). */
public final class DtoMapper {

    public static final String PLACEHOLDER_IMAGE = "/images/pitch-placeholder.svg";

    private DtoMapper() {
    }

    public static UserDto user(User u) {
        return new UserDto(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole(), u.isEnabled(),
                u.effectivePermissions(), u.getJobTitle(), u.getCreatedAt());
    }

    public static ImageDto image(PitchImage i) {
        return new ImageDto(i.getId(), i.getUrl(), i.getCaption());
    }

    public static PitchSummaryDto pitchSummary(Pitch p, Integer availableSlots, Boolean availableForRequest) {
        String cover = p.getImages().isEmpty() ? PLACEHOLDER_IMAGE : p.getImages().get(0).getUrl();
        String desc = p.getDescription();
        String shortDesc = desc.length() > 140 ? desc.substring(0, 137) + "..." : desc;
        return new PitchSummaryDto(p.getId(), p.getName(), p.getLocation(), p.getSize(), p.getSize().getLabel(),
                p.getSurface(), p.getCapacity(), p.getHourlyPrice(), p.getOpenTime(), p.getCloseTime(), p.isActive(),
                p.getFacilities().isEmpty() ? EnumSet.noneOf(com.fpms.domain.Facility.class) : EnumSet.copyOf(p.getFacilities()),
                cover, shortDesc, availableSlots, availableForRequest);
    }

    public static List<ImageDto> images(Pitch p) {
        return p.getImages().stream().map(DtoMapper::image).toList();
    }

    public static PricingRuleDto pricingRule(PricingRule r) {
        return new PricingRuleDto(r.getId(), r.getName(), r.getRuleType(),
                r.getPitch() == null ? null : r.getPitch().getId(),
                r.getPitch() == null ? "All pitches" : r.getPitch().getName(),
                r.getDays(), r.getStartTime(), r.getEndTime(), r.getValidFrom(), r.getValidTo(),
                r.getPercentChange(), r.isActive());
    }

    public static PaymentDto payment(Payment p) {
        if (p == null) {
            return null;
        }
        Booking b = p.getBooking();
        return new PaymentDto(p.getId(), b.getReference(), p.getAmount(), p.getMethod(), p.getStatus(), p.getPaidAt(),
                p.getConfirmedBy() == null ? null : p.getConfirmedBy().getFullName(), p.getNote(), p.getCreatedAt(),
                b.getPitch().getName(), b.getCustomer().getFullName(), b.getStartTime(), b.getStatus());
    }

    public static BookingDto booking(Booking b, BookingPolicy policy, LocalDateTime now) {
        User c = b.getCustomer();
        Pitch p = b.getPitch();
        LocalDateTime deadline = b.getStartTime().minusHours(policy.cancellationDeadlineHours());
        boolean cancellable = BookingStatus.OPEN.contains(b.getStatus()) && !now.isAfter(deadline);
        return new BookingDto(b.getId(), b.getReference(), p.getId(), p.getName(), p.getLocation(),
                c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), b.getStartTime(), b.getEndTime(),
                b.getDurationMinutes(), b.getTotalPrice(), b.getStatus(), b.getNotes(), b.getStatusReason(),
                payment(b.getPayment()), cancellable, deadline, b.getCreatedAt());
    }
}
