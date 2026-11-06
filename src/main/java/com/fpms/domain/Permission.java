package com.fpms.domain;

/**
 * Fine-grained permissions that can be granted to EMPLOYEE accounts.
 * ADMIN accounts implicitly hold every permission; CUSTOMER accounts hold none.
 */
public enum Permission {
    VIEW_BOOKINGS,
    MANAGE_BOOKINGS,
    CONFIRM_PAYMENTS,
    VIEW_SCHEDULE,
    MANAGE_SCHEDULE,
    VIEW_CUSTOMERS,
    VIEW_REPORTS
}
