# Database Design

The production database is PostgreSQL (`football_pitch_db`). The schema is created and versioned by Flyway at
application start-up; Hibernate only validates it (`ddl-auto: validate`).

| Migration | Location | Purpose |
|---|---|---|
| `V1__initial_schema.sql` | `db/migration/common` | All tables, keys, check constraints and indexes |
| `V2__reference_data.sql` | `db/migration/common` | Default working hours and system settings |
| `V3__booking_overlap_exclusion.sql` | `db/migration/postgresql` | `btree_gist` exclusion constraint against overlapping bookings |
| `V3__h2_placeholder.sql` | `db/migration/h2` | No-op so the version sequence is identical on H2 (tests) |

The `{vendor}` placeholder in `spring.flyway.locations` selects the PostgreSQL or H2 folder automatically.

## Entity-relationship overview

```
users 1---0..1 customer_profiles
users 1---*    user_permissions
users 1---*    bookings (customer_id) *---1 pitches
bookings 1---1 payments                       payments *---0..1 users (confirmed_by)
pitches 1---*  pitch_images
pitches 1---*  pitch_facilities
pitches 1---*  pricing_rules (pitch_id nullable = applies to all pitches)
pitches 1---*  blocked_times (pitch_id nullable = whole facility)
users 1---*    notifications
audit_logs, working_hours, system_settings (stand-alone)
```

## Tables

| Table | Purpose | Key columns and constraints |
|---|---|---|
| `users` | All accounts (customers, employees, administrators) | `email` unique; `role` in CUSTOMER/EMPLOYEE/ADMIN; `password_hash` (BCrypt); `failed_login_attempts`, `locked_until` for lockout; `enabled` |
| `customer_profiles` | Optional customer details | PK = FK `user_id` (cascade delete); city, date of birth, preferred position |
| `user_permissions` | Fine-grained employee permissions | PK (`user_id`, `permission`) |
| `pitches` | Bookable pitches | `name` unique; size, surface, capacity > 0, `hourly_price` >= 0, `open_time` < `close_time`, `active` |
| `pitch_facilities` | Facilities per pitch (floodlights, parking, ...) | PK (`pitch_id`, `facility`) |
| `pitch_images` | Image URLs with caption and order | FK `pitch_id` (cascade delete) |
| `bookings` | Reservations | `reference` unique; FKs to customer and pitch; `end_time` > `start_time`; `total_price` >= 0; `status` in PENDING/CONFIRMED/CANCELLED/COMPLETED/REJECTED; `version` (optimistic locking) |
| `payments` | One payment record per booking | `booking_id` unique; `method` in CASH_AT_FACILITY/MANUAL_TRANSFER; `status` in UNPAID/PENDING_VERIFICATION/PAID/REFUNDED; `confirmed_by` staff user |
| `pricing_rules` | Weekend, peak-hour and promotion adjustments | `rule_type` in WEEKEND/PEAK_HOUR/PROMOTION; `percent_change` between -90 and 200; optional days, time window, validity dates, pitch |
| `working_hours` | Facility opening hours per weekday | `day_of_week` unique; `close_time` > `open_time`; `is_open` |
| `blocked_times` | Maintenance, blocked and holiday periods | `block_type` in MAINTENANCE/BLOCKED/HOLIDAY; `end_time` > `start_time`; `pitch_id` null = all pitches |
| `notifications` | In-app notifications | FK `user_id`; `is_read`; optional `booking_reference` |
| `audit_logs` | Who did what and when | actor, action, entity type/id, details |
| `system_settings` | Editable booking policy and facility information | key/value pairs (see below) |

### Indexes

`ix_users_role`, `ix_pitches_active`, `ix_pitch_images_pitch`, `ix_bookings_pitch_time (pitch_id, start_time, end_time)`,
`ix_bookings_customer`, `ix_bookings_status`, `ix_bookings_start`, `ix_payments_status`, `ix_blocked_times_range`,
`ix_notifications_user (user_id, is_read)` and `ix_audit_logs_created`.

## Preventing double bookings

Three independent layers make overlapping reservations impossible:

1. **Overlap query** - `AvailabilityService` refuses a request when an active booking (PENDING, CONFIRMED or
   COMPLETED) on the same pitch satisfies `existing.start < new.end AND existing.end > new.start`. Bookings that merely
   touch (one ends exactly when the next starts) are allowed.
2. **Pessimistic lock** - the pitch row is read with `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) before the overlap
   check, so concurrent booking transactions for the same pitch run one after another.
3. **Exclusion constraint (PostgreSQL)** - even if the application logic were bypassed, the database refuses the row:

```sql
ALTER TABLE bookings ADD CONSTRAINT ex_bookings_no_overlap
    EXCLUDE USING gist (pitch_id WITH =, tsrange(start_time, end_time, '[)') WITH &&)
    WHERE (status IN ('PENDING', 'CONFIRMED', 'COMPLETED'));
```

In addition, `bookings.version` provides optimistic locking for concurrent status changes by staff.

## Status values

| Entity | Values | Meaning |
|---|---|---|
| Booking | PENDING | Created by a customer, waiting for staff confirmation |
| | CONFIRMED | Accepted by staff (or automatically when `booking.auto-confirm` is true) |
| | COMPLETED | Marked as played by staff after the start time |
| | CANCELLED | Cancelled by the customer (before the deadline) or by staff, or by a blocking period |
| | REJECTED | Declined by staff |
| Payment | UNPAID | Nothing paid yet (default) |
| | PENDING_VERIFICATION | Customer reported a manual transfer; staff must verify |
| | PAID | Staff confirmed cash at the facility or the transfer |
| | REFUNDED | Money returned for a cancelled or rejected booking |

## System settings (seeded by V2)

| Key | Default | Meaning |
|---|---|---|
| `booking.slot-interval-minutes` | 30 | Start-time and duration granularity (read-only) |
| `booking.min-duration-minutes` | 60 | Minimum duration |
| `booking.max-duration-minutes` | 180 | Maximum duration |
| `booking.max-advance-days` | 30 | Booking horizon |
| `booking.min-lead-minutes` | 30 | Minimum time between now and start |
| `booking.cancellation-deadline-hours` | 24 | Customer cancellation deadline |
| `booking.auto-confirm` | false | Confirm new bookings automatically |
| `facility.name`, `facility.currency`, `facility.phone`, `facility.address` | Golden Goal Sports Park, JOD, ... | Facility information shown to customers |

Default working hours: 08:00-23:00 every day except Friday (10:00-23:00).
