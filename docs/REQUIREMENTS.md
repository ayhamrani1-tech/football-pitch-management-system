# Functional Requirements

The same requirements are stored in `tools/report/requirements.json`, which the report generator reads.

## Overview

| ID | Title | Actor |
|---|---|---|
| FR-01 | User Registration | Visitor |
| FR-02 | Login and Logout | Customer, Employee, Administrator |
| FR-03 | Manage Customer Profile | Customer |
| FR-04 | Browse Available Pitches | Visitor, Customer |
| FR-05 | Search and Filter Pitches | Visitor, Customer |
| FR-06 | View Pitch Details | Visitor, Customer, Administrator |
| FR-07 | View Available Time Slots | Visitor, Customer |
| FR-08 | Create a Reservation | Customer |
| FR-09 | Calculate Booking Price | Visitor, Customer, Administrator |
| FR-10 | Prevent Overlapping Reservations | System |
| FR-11 | View Booking History | Customer |
| FR-12 | Cancel a Booking | Customer |
| FR-13 | Notifications | Customer, Administrator |
| FR-14 | Administrator Login and Role-Based Access Control | Administrator, Employee |
| FR-15 | Manage Pitches | Administrator |
| FR-16 | Manage Booking Requests | Administrator, Employee (MANAGE_BOOKINGS / VIEW_BOOKINGS) |
| FR-17 | Working Hours and Schedules | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| FR-18 | Maintenance and Blocked Time | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| FR-19 | Payments | Customer, Administrator, Employee (CONFIRM_PAYMENTS) |
| FR-20 | Reports | Administrator, Employee (VIEW_REPORTS) |

## FR-01 User Registration

| Field | Value |
|---|---|
| **Actor(s)** | Visitor |
| **Description** | A visitor creates a customer account by entering a full name, an email address, a phone number, a password and the password confirmation. The system validates every field, stores the password as a BCrypt hash, creates an empty customer profile, sends a welcome notification and signs the new customer in by returning a JWT access token. |

### Preconditions

- The visitor is not signed in.
- The email address is not registered to another account.

### Business rules

- Full name: 2-100 characters, starts with a letter; letters, spaces, apostrophes, dots and hyphens only.
- Email: valid format, at most 120 characters, unique (case-insensitive).
- Phone: 7-15 digits, optional leading +, spaces and dashes allowed.
- Password: 8-64 characters containing at least one letter and one digit; confirmation must match.
- New accounts always receive the CUSTOMER role.

### Implementation

- AuthController.register
- AuthService.register
- ValidationRules.validateRegistration

## FR-02 Login and Logout

| Field | Value |
|---|---|
| **Actor(s)** | Customer, Employee, Administrator |
| **Description** | A registered user signs in with email and password and receives a signed JWT (HMAC-SHA256, configurable lifetime of 480 minutes by default) containing the user id, role and a unique token id. Wrong credentials produce one generic message so that the existence of an account is not revealed. After five consecutive failures the account is locked for 15 minutes. Logging out revokes the token id so that the same token can no longer be used. |

### Preconditions

- The user account exists and is enabled (for successful login).
- For logout, the user holds a valid token.

### Business rules

- Email comparison is case-insensitive.
- Missing or blank email and missing or empty password are rejected with CREDENTIALS_REQUIRED.
- By default the fifth consecutive failure starts a 15-minute lock and still returns HTTP 401; subsequent login attempts during the lock return HTTP 423 ACCOUNT_LOCKED.
- Deactivated accounts cannot sign in (HTTP 403 for otherwise valid credentials).
- Revoked, expired, invalid or disabled-user tokens do not authenticate.

### Implementation

- AuthController.login/logout/me
- AuthService.login/logout
- JwtService
- JwtAuthenticationFilter
- TokenRevocationService

## FR-03 Manage Customer Profile

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer views the profile (account details plus total bookings, upcoming bookings and unread notifications), updates name, phone, city, date of birth and preferred position, and changes the password after confirming the current one. |

### Preconditions

- The customer is signed in with a valid token.

### Business rules

- The updated name and phone must pass registration field validation. Trimmed city and preferred position have maxima of 60 and 30 characters; blank optional text is stored as null.
- If supplied, date of birth must give an age between 10 and 100 years and cannot be in the future.
- Password change requires the correct current password; the new password follows the registration rules, must differ from the current one, and must match its confirmation.

### Implementation

- CustomerController.profile/updateProfile/changePassword
- ProfileService.get/update/validateProfile/changePassword
- ValidationRules.validateName/validatePhone/validatePassword

## FR-04 Browse Available Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | Anyone can list the active pitches of the facility with name, size, surface, capacity, hourly price, opening hours, facilities, cover image and a short description. When a date is supplied the list shows how many free slots each pitch has that day and, optionally, only pitches that still have free slots. |

### Preconditions

- No sign-in is required; the active pitch list may be empty.

### Business rules

- Inactive pitches are never listed publicly.
- Dates before today or beyond the configured advance window (30 days by default) have no bookable slots.
- Pitches are sorted by name.

### Implementation

- PublicController.browse
- PitchService.browse
- AvailabilityService.availability
- DtoMapper.pitchSummary

## FR-05 Search and Filter Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | Filter active pitches by free text (name, location or description), pitch size, surface and hourly price. A selected date adds slot counts. A date and start time add requested-slot availability; enable onlyAvailable to exclude pitches that are not available. |

### Preconditions

- No sign-in is required.

### Business rules

- Prices must be non-negative; bounds are inclusive and minimum price cannot exceed maximum price.
- Start time requires a date; a supplied duration also requires a start time and must be 1-480 minutes at the filter-input level.
- Requested-slot availability additionally applies booking policy (including duration bounds and alignment). If duration is omitted, the requested slot uses the policy minimum.
- Unknown enumeration values (size, surface) are rejected with MALFORMED_REQUEST. Multiple supplied filters are combined with AND.

### Implementation

- PublicController.browse
- PitchService.browse/validateFilter/matchesFilter/isRequestedSlotFree
- AvailabilityService.validateBooking

## FR-06 View Pitch Details

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer, Administrator |
| **Description** | The pitch details page shows the full description, location, size, surface, capacity, hourly price, facilities, the image gallery, the weekly opening schedule (pitch hours intersected with facility working hours) and the pricing rules that can apply to the pitch. |

### Preconditions

- The pitch must exist for successful retrieval. Viewing an inactive pitch requires the ADMIN role.

### Business rules

- Unknown or inactive pitch IDs return HTTP 404 to the public; a non-numeric path ID is malformed.
- An administrator can open inactive pitches through the admin endpoint.
- Weekly opening times are the intersection of pitch and facility hours on open days. Windows that only touch have no overlap; details mark the day closed.

### Implementation

- PublicController.details
- AdminController.pitch
- PitchService.details
- PricingService.rulesForPitch

## FR-07 View Available Time Slots

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | For a chosen pitch and date the system returns every 30-minute slot between the effective opening and closing time with its status (AVAILABLE, BOOKED, BLOCKED or PAST), the hourly rate of the slot after pricing rules and, for blocked slots, the reason. |

### Preconditions

- The pitch exists and is active.

### Business rules

- Effective hours = pitch hours intersected with the facility working hours of that weekday.
- Slots starting before the configured lead time (default 30 minutes) or beyond the advance window (default 30 days) are PAST.
- For the remaining slots, an occupying PENDING, CONFIRMED or COMPLETED booking takes precedence as BOOKED, followed by an overlapping block as BLOCKED; otherwise the slot is AVAILABLE.
- On a closed day open=false and no slots are returned.

### Implementation

- PublicController.availability
- PitchService.availability
- AvailabilityService.availability/operatingWindow
- PricingService.hourlyRateAt

## FR-08 Create a Reservation

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer reserves a pitch by choosing date, start time and duration (and optional notes). The system validates the request against the booking policy, locks the pitch row, re-checks availability, calculates the price, stores the booking with a unique reference (FP-yyMMdd-XXXXX) and an UNPAID cash payment record, and notifies the customer. The booking is PENDING until staff confirm it, or CONFIRMED immediately when auto-confirm is enabled. |

### Preconditions

- The customer is signed in with the CUSTOMER role.
- The pitch exists and is active.

### Business rules

- Start time on a 30-minute boundary; duration in 30-minute steps between the policy minimum and maximum (60-180 minutes by default).
- The policy controls lead time and the date horizon (default: at least 30 minutes from now and up to 30 days ahead).
- The booking must lie within the effective opening hours on the same day.
- Trimmed notes may have at most 500 characters.
- Staff accounts cannot create customer bookings (HTTP 403).

### Implementation

- CustomerController.createBooking
- BookingService.create/requireBookingInputs/generateReference
- AvailabilityService.validateBooking/validateRules/checkConflicts

## FR-09 Calculate Booking Price

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer, Administrator |
| **Description** | The price of a reservation is calculated per 30-minute segment from the pitch hourly rate. For every segment the percentages of all applicable active pricing rules (weekend, peak hour, promotion; global or pitch-specific, optionally limited by days, time window and validity dates) are added and applied. The total is never negative and is rounded half-up to two decimals. Customers can request a quote before booking; administrators manage the pricing rules. |

### Preconditions

- The pitch exists. Pricing rules are optional.

### Business rules

- Segment price = hourly rate / 2 x (1 + sum of rule percentages / 100), minimum 0.
- Rule percentage must be between -90 and +200; if supplied, both window times must align and be ordered; validity dates may not be reversed.
- The quote and stored booking use the same pricing logic; the amount can change if the price or applicable rules change before booking.

### Implementation

- PublicController.quote
- BookingService.quote
- PricingService.calculate/ruleApplies/validateRule/createRule/updateRule/deleteRule

## FR-10 Prevent Overlapping Reservations

| Field | Value |
|---|---|
| **Actor(s)** | System |
| **Description** | The system guarantees that a pitch is never reserved twice for overlapping time. Booking creation and rescheduling take a pessimistic write lock on the pitch row, then search for overlapping active bookings and blocked periods inside the same transaction. On PostgreSQL an exclusion constraint (btree_gist, tsrange [start, end)) rejects any overlapping active booking even if the application check were bypassed. |

### Preconditions

- A booking or blocked period may already exist for the pitch.

### Business rules

- Two intervals overlap when newStart < existingEnd and existingStart < newEnd (touching intervals do not overlap).
- Only PENDING, CONFIRMED and COMPLETED bookings occupy a slot; cancelled and rejected bookings free it.
- Overlap with a booking returns HTTP 409 SLOT_UNAVAILABLE; overlap with a block returns HTTP 409 SLOT_BLOCKED.
- A database constraint violation is reported as HTTP 409 DATA_CONFLICT.

### Implementation

- BookingService.create/reschedule
- AvailabilityService.validateBooking/checkConflicts/overlaps
- PitchRepository.findByIdForUpdate
- BookingRepository.findOverlapping
- BlockedTimeRepository.findOverlapping
- V3__booking_overlap_exclusion.sql (PostgreSQL)

## FR-11 View Booking History

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer lists the own reservations filtered by scope (ALL, UPCOMING, PAST, CANCELLED) and opens a single booking by reference with its payment information. Bookings of other customers are never revealed. |

### Preconditions

- The customer is signed in.

### Business rules

- CANCELLED and REJECTED are assigned to CANCELLED first; otherwise COMPLETED or ended (end at or before now) are PAST, and the rest are UPCOMING. ALL does not filter these categories.
- Upcoming bookings are sorted by start time ascending; the other scopes use repository order (start descending).
- Reference input is trimmed and normalised to uppercase; another customer's reference returns HTTP 404.

### Implementation

- CustomerController.myBookings/myBooking
- BookingService.myBookings/myBooking/classify/findOwned
- BookingRepository.findByCustomerId

## FR-12 Cancel a Booking

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A customer cancels an own PENDING or CONFIRMED booking up to the configured cancellation deadline (24 hours before the start by default) with an optional reason. The slot is released and a cancellation notification is created. |

### Preconditions

- The customer is signed in and owns the booking.
- The booking is PENDING or CONFIRMED.

### Business rules

- Cancellation is allowed at or before the deadline (HTTP 422 CANCELLATION_DEADLINE_PASSED when too late).
- Completed, rejected or already cancelled bookings cannot be cancelled (HTTP 409 INVALID_STATUS_TRANSITION).
- An optional trimmed reason may have at most 500 characters.

### Implementation

- CustomerController.cancel
- BookingService.cancelByCustomer/findOwned/validateReason/isWithinCancellationWindow

## FR-13 Notifications

| Field | Value |
|---|---|
| **Actor(s)** | Customer, Administrator |
| **Description** | Customers receive in-app notifications when they register and when a booking is created, confirmed, rejected, cancelled, rescheduled or completed, and when a payment is confirmed or refunded. Customers list notifications, see the unread count and mark one or all as read. Administrators broadcast announcements to all active customers. |

### Preconditions

- The customer is signed in; announcements require the ADMIN role.

### Business rules

- A customer can only read and update own notifications (HTTP 404 otherwise).
- Announcement title 3-150 characters and message 5-1000 characters.

### Implementation

- CustomerController.notifications/unread/markRead/markAllRead
- AdminController.announce
- NotificationService

## FR-14 Administrator Login and Role-Based Access Control

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee |
| **Description** | Staff sign in through the same secure login. Every administration endpoint is protected by role and permission checks: ADMIN has every permission; EMPLOYEE accounts hold an explicit subset of VIEW_BOOKINGS, MANAGE_BOOKINGS, CONFIRM_PAYMENTS, VIEW_SCHEDULE, MANAGE_SCHEDULE, VIEW_CUSTOMERS and VIEW_REPORTS; CUSTOMER accounts cannot use administration functions. Administrators create, update, enable and disable employee accounts. |

### Preconditions

- The staff account exists and is enabled.

### Business rules

- No or invalid token: HTTP 401; valid token without the required role or permission: HTTP 403.
- Pitch, pricing, employee, settings and announcement management is ADMIN-only.
- An administrator cannot deactivate or demote the own account.

### Implementation

- SecurityConfig
- PermissionService
- AppUserPrincipal
- UserAdminService

## FR-15 Manage Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Administrator |
| **Description** | The administrator creates, edits, activates, deactivates and deletes pitches and manages their images (PNG, JPEG or WebP up to 5 MiB, verified by file signature). |

### Preconditions

- The administrator is signed in.

### Business rules

- Name 3-100 characters and unique (case-insensitive); description 10-2000; location 3-200.
- Hourly price 10.00-1000.00, at most two decimal places; capacity at least the minimum players of the size and at most 30.
- Opening times aligned to 30 minutes, closing after opening, open period at least 60 minutes.
- A pitch with upcoming bookings or booking history cannot be deleted; it can be deactivated instead.
- At most eight images per pitch; optional image captions may have up to 150 characters.

### Implementation

- AdminController.createPitch/updatePitch/setPitchStatus/deletePitch/uploadImage/deleteImage
- PitchService.create/update/setActive/delete/validate/addImage/deleteImage
- ImageStorageService.store/deleteIfLocal

## FR-16 Manage Booking Requests

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_BOOKINGS / VIEW_BOOKINGS) |
| **Description** | Staff search and filter reservations, confirm or reject pending requests, cancel bookings, mark started bookings as completed, or move an open booking to a free slot on the same pitch with automatic re-pricing. Customers are notified of status changes and rescheduling. |

### Preconditions

- The staff member is signed in with VIEW_BOOKINGS (search) or MANAGE_BOOKINGS (changes).

### Business rules

- Search uses a trimmed, lowercased SQL LIKE pattern (%term%) across booking reference and customer name, email or phone; it does not search the pitch name. Pitch ID, status and start-date filters combine with AND; both date bounds are inclusive.
- Results are sorted by start descending; page index is clamped to at least 0 and page size to 1-100.
- Allowed transitions: PENDING to CONFIRMED, REJECTED or CANCELLED; CONFIRMED to COMPLETED or CANCELLED. Completion is allowed at or after the scheduled start.
- Rejection and staff cancellation require a non-blank trimmed reason of at most 500 characters.
- Only open bookings can be rescheduled; availability excludes the booking being moved. Payment amount is updated unless the payment is PAID or REFUNDED.

### Implementation

- AdminController.bookings/booking/confirm/reject/cancel/complete/reschedule
- BookingService.search/buildSpec/get/confirm/reject/cancelByStaff/complete/reschedule
- BookingStatus.canTransitionTo

## FR-17 Working Hours and Schedules

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| **Description** | Staff maintain the facility working hours for each weekday (open or closed, opening and closing time) and view a day, week or month calendar of bookings and blocked periods, optionally filtered by pitch. |

### Preconditions

- The staff member is signed in with VIEW_SCHEDULE to read hours or the calendar, or MANAGE_SCHEDULE to update hours.

### Business rules

- An update contains at least one weekday; each supplied day has opening and closing times aligned to 30 minutes, in order, at least 60 minutes apart. A weekday may appear only once.
- Calendar range: both dates required, the end may be at most 62 days after the start, and both calendar dates are included.
- Calendar bookings are included by start date; intersecting blocks are included, including facility-wide blocks when a pitch is selected.
- New hours apply to new bookings and slot availability.

### Implementation

- AdminController.workingHours/updateWorkingHours/schedule
- ScheduleService.workingHours/updateWorkingHours/validateWorkingHours/isAligned/events

## FR-18 Maintenance and Blocked Time

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| **Description** | Staff block one pitch or the whole facility for MAINTENANCE or BLOCKED time; HOLIDAY always applies to the whole facility. If the period overlaps open bookings, the request is refused unless staff opt to cancel them, in which case the bookings are cancelled and customers are notified. Blocks can be listed and removed. |

### Preconditions

- The staff member is signed in with MANAGE_SCHEDULE to create or remove blocks, or VIEW_SCHEDULE to list them.

### Business rules

- Start and end are required. The end must be strictly after the start and now; the exact duration cannot exceed 31 days. Block times do not have to align to half-hour slots.
- MAINTENANCE and BLOCKED may supply an existing pitch ID or omit it for the whole facility; HOLIDAY cannot supply a pitch ID.
- A trimmed reason must have 3-300 characters.
- Conflict cancellation applies to open (PENDING and CONFIRMED) bookings. Creation locks the affected pitch rows before checking conflicts, acquiring facility-wide locks in pitch ID order.

### Implementation

- AdminController.blocks/createBlock/deleteBlock
- ScheduleService.createBlock/deleteBlock/blocks/validateBlock
- PitchRepository.findByIdForUpdate/lockAllInIdOrder

## FR-19 Payments

| Field | Value |
|---|---|
| **Actor(s)** | Customer, Administrator, Employee (CONFIRM_PAYMENTS) |
| **Description** | No online payment is used. Every booking starts with an UNPAID payment for cash at the facility. A customer may report a manual bank transfer (status PENDING_VERIFICATION). Only staff can confirm a payment as PAID (cash or verified transfer) and record a refund for a paid booking that was cancelled or rejected. |

### Preconditions

- A booking with its payment record exists.

### Business rules

- The owning customer can report only an UNPAID payment on a PENDING or CONFIRMED booking; trimmed transfer note is 4-300 characters.
- Confirmation only for PENDING, CONFIRMED or COMPLETED bookings; already PAID or REFUNDED payments cannot be confirmed.
- Refund only for PAID payments of CANCELLED or REJECTED bookings; optional staff confirmation/refund notes have a trimmed limit of 300 characters.
- Customers cannot confirm a payment as PAID (HTTP 403).

### Implementation

- CustomerController.reportPayment
- AdminController.payments/confirmPayment/refund
- PaymentService.list/submitManualPayment/confirm/refund/validateNote

## FR-20 Reports

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (VIEW_REPORTS) |
| **Description** | Management reports for a chosen period: totals (bookings, effective bookings, completed, cancelled, rejected, cancellation rate, revenue from paid payments, booked hours, new and active customers), a daily, weekly or monthly trend, top pitches, utilisation per pitch (booked hours versus available hours) and customer activity, plus a CSV export of the bookings. |

### Preconditions

- The staff member is signed in with VIEW_REPORTS.

### Business rules

- Both dates required; the end cannot precede the start; the period may contain at most 366 calendar days inclusive. It filters on booking start date.
- Revenue counts only PAID payments; refunded payments count as 0.
- CSV values are escaped and protected against spreadsheet formula injection.

### Implementation

- AdminController.report/exportCsv
- ReportService.generate/build/validateRange/exportCsv
