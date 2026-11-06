package com.fpms.domain;

import java.util.EnumSet;
import java.util.Set;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    COMPLETED,
    REJECTED;

    /** Statuses that occupy a pitch time slot. */
    public static final Set<BookingStatus> OCCUPYING = EnumSet.of(PENDING, CONFIRMED, COMPLETED);

    /** Statuses that still lie ahead and may be changed. */
    public static final Set<BookingStatus> OPEN = EnumSet.of(PENDING, CONFIRMED);

    public boolean canTransitionTo(BookingStatus target) {
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == REJECTED || target == CANCELLED;
            case CONFIRMED -> target == CANCELLED || target == COMPLETED;
            default -> false;
        };
    }
}
