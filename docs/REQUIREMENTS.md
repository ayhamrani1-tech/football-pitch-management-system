# Functional Requirements

_Generated from tools/report/requirements.json, the same catalogue used for the submission report. Edit that file and rerun scripts\generate-pdf.bat instead of editing this page._

**Requirement overview**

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
| FR-18 | Maintenance and Blocked Time | Administrator, Employee (MANAGE_SCHEDULE) |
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

- Full name: 2-100 characters; letters, spaces, apostrophes, dots and hyphens only.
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
- Blank email or password is rejected with CREDENTIALS_REQUIRED.
- 5 failed attempts lock the account for 15 minutes (HTTP 423 ACCOUNT_LOCKED).
- Deactivated accounts cannot sign in (HTTP 403).
- Revoked, expired, tampered or disabled-user tokens are rejected with HTTP 401.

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

- City at most 60 characters; preferred position at most 30 characters; blank optional values are stored as empty.
- Date of birth must give an age between 10 and 100 years and cannot be in the future.
- Password change requires the correct current password; the new password follows the registration rules and must differ from the current one.

### Implementation

- CustomerController.profile/updateProfile/changePassword
- ProfileService
- ValidationRules.validateProfile

## FR-04 Browse Available Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | Anyone can list the active pitches of the facility with name, size, surface, capacity, hourly price, opening hours, facilities, cover image and a short description. When a date is supplied the list shows how many free slots each pitch has that day and, optionally, only pitches that still have free slots. |

### Preconditions

- At least one pitch exists. No sign-in is required.

### Business rules

- Inactive pitches are never listed publicly.
- Dates before today or more than 30 days ahead have no bookable slots.
- Pitches are sorted by name.

### Implementation

- PublicController.browse
- PitchService.browse
- DtoMapper.pitchSummary

## FR-05 Search and Filter Pitches

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer |
| **Description** | The pitch list can be narrowed by free text (name, location or description), pitch size, surface type, minimum and maximum hourly price, and by a requested date, start time and duration so that only pitches free at that time are returned. |

### Preconditions

- No sign-in is required.

### Business rules

- Prices must be non-negative and minimum price cannot exceed maximum price.
- A start time or duration requires a date; duration must be 1-480 minutes.
- Unknown enumeration values (size, surface) are rejected with MALFORMED_REQUEST.
- Filters are combined with logical AND.

### Implementation

- PitchService.browse/validateFilter/matchesFilter/isRequestedSlotFree

## FR-06 View Pitch Details

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer, Administrator |
| **Description** | The pitch details page shows the full description, location, size, surface, capacity, hourly price, facilities, the image gallery, the weekly opening schedule (pitch hours intersected with facility working hours) and the pricing rules that can apply to the pitch. |

### Preconditions

- The pitch exists. Inactive pitches are visible to staff only.

### Business rules

- Unknown or inactive pitch ids return HTTP 404 to the public.
- Staff with the admin endpoint can open inactive pitches.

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
- Slots starting before now + 30 minutes lead time, or more than 30 days ahead, are PAST.
- Slots overlapping PENDING, CONFIRMED or COMPLETED bookings are BOOKED; slots overlapping maintenance, blocked periods or holidays are BLOCKED.
- On a closed day open=false and no slots are returned.

### Implementation

- PublicController.availability
- PitchService.availability
- AvailabilityService

## FR-08 Create a Reservation

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer reserves a pitch by choosing date, start time and duration (and optional notes). The system validates the request against the booking policy, locks the pitch row, re-checks availability, calculates the price, stores the booking with a unique reference (FP-yyMMdd-XXXXX) and an UNPAID cash payment record, and notifies the customer. The booking is PENDING until staff confirm it, or CONFIRMED immediately when auto-confirm is enabled. |

### Preconditions

- The customer is signed in with the CUSTOMER role.
- The pitch exists and is active.

### Business rules

- Start time on a 30-minute boundary; duration 60-180 minutes in 30-minute steps.
- Start at least 30 minutes from now and at most 30 days ahead.
- The booking must lie within the effective opening hours.
- Notes at most 500 characters.
- Staff accounts cannot create customer bookings (HTTP 403).

### Implementation

- CustomerController.createBooking
- BookingService.create/validateRules/generateReference

## FR-09 Calculate Booking Price

| Field | Value |
|---|---|
| **Actor(s)** | Visitor, Customer, Administrator |
| **Description** | The price of a reservation is calculated per 30-minute segment from the pitch hourly rate. For every segment the percentages of all applicable active pricing rules (weekend, peak hour, promotion; global or pitch-specific, optionally limited by days, time window and validity dates) are added and applied. The total is never negative and is rounded half-up to two decimals. Customers can request a quote before booking; administrators manage the pricing rules. |

### Preconditions

- The pitch exists. Pricing rules are optional.

### Business rules

- Segment price = hourly rate / 2 x (1 + sum of rule percentages / 100), minimum 0.
- Rule percentage must be between -90 and +200; time windows must be aligned and ordered; validity dates ordered.
- The stored booking price equals the quoted price at booking time.
- Demo rules: Weekend +20% (Fri, Sat), Peak hours +15% (18:00-22:00), Morning saver -20% (Sun-Thu 08:00-12:00).

### Implementation

- PublicController.quote
- BookingService.quote
- PricingService.calculate/ruleApplies/validateRule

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

- BookingService.create/reschedule/checkConflicts
- PitchRepository.findByIdForUpdate
- BookingRepository.findOverlapping
- V3__booking_overlap_exclusion.sql

## FR-11 View Booking History

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A signed-in customer lists the own reservations filtered by scope (ALL, UPCOMING, PAST, CANCELLED) and opens a single booking by reference with its payment information. Bookings of other customers are never revealed. |

### Preconditions

- The customer is signed in.

### Business rules

- UPCOMING = PENDING or CONFIRMED and not yet ended; PAST = COMPLETED or ended; CANCELLED = CANCELLED or REJECTED.
- Upcoming bookings are sorted by start time ascending, the others descending.
- References are matched case-insensitively; another customer's reference returns HTTP 404.

### Implementation

- CustomerController.myBookings/myBooking
- BookingService.myBookings/myBooking/matchesScope

## FR-12 Cancel a Booking

| Field | Value |
|---|---|
| **Actor(s)** | Customer |
| **Description** | A customer cancels an own PENDING or CONFIRMED booking up to the cancellation deadline (24 hours before the start) with an optional reason. The slot is released immediately and a cancellation notification is created. |

### Preconditions

- The customer is signed in and owns the booking.
- The booking is PENDING or CONFIRMED.

### Business rules

- Cancellation is allowed only while start time - now >= 24 hours (HTTP 422 CANCELLATION_DEADLINE_PASSED otherwise).
- Completed, rejected or already cancelled bookings cannot be cancelled (HTTP 409 INVALID_STATUS_TRANSITION).
- Reason at most 500 characters.

### Implementation

- CustomerController.cancel
- BookingService.cancelByCustomer
- BookingStatus.canTransitionTo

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
| **Description** | The administrator creates, edits, activates, deactivates and deletes pitches and manages their images (PNG, JPEG or WEBP up to 5 MB, verified by file signature). |

### Preconditions

- The administrator is signed in.

### Business rules

- Name 3-100 characters and unique (case-insensitive); description 10-2000; location 3-200.
- Hourly price 10.00-1000.00; capacity at least the minimum players of the size and at most 30.
- Opening times aligned to 30 minutes, closing after opening, open period at least 60 minutes.
- A pitch with upcoming bookings cannot be deleted; a pitch with booking history should be deactivated instead.

### Implementation

- AdminController pitch endpoints
- PitchService.create/update/setActive/delete
- ImageStorageService

## FR-16 Manage Booking Requests

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_BOOKINGS / VIEW_BOOKINGS) |
| **Description** | Staff search and filter reservations (reference, customer, pitch, status, date range, paging), confirm or reject pending requests, cancel bookings on behalf of the facility, mark bookings that took place as completed, and reschedule bookings to a free slot with automatic re-pricing. Customers are notified of every change. |

### Preconditions

- The staff member is signed in with VIEW_BOOKINGS (search) or MANAGE_BOOKINGS (changes).

### Business rules

- Allowed transitions: PENDING to CONFIRMED, REJECTED or CANCELLED; CONFIRMED to COMPLETED or CANCELLED.
- Rejection and staff cancellation require a reason of at most 500 characters.
- A booking can be completed only after it has started.
- Rescheduling follows all FR-08 and FR-10 rules; an unpaid payment amount follows the new price.
- Page size is clamped to 1-100.

### Implementation

- AdminController booking endpoints
- BookingService.search/confirm/reject/cancelByStaff/complete/reschedule

## FR-17 Working Hours and Schedules

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| **Description** | Staff maintain the facility working hours for each weekday (open or closed, opening and closing time) and view a day, week or month calendar of bookings and blocked periods, optionally filtered by pitch. |

### Preconditions

- The staff member is signed in with VIEW_SCHEDULE (calendar) or MANAGE_SCHEDULE (changes).

### Business rules

- Times aligned to 30 minutes, closing after opening, open period at least 60 minutes; a day may appear only once.
- Calendar range: end not before start, at most 62 days.
- New hours apply to new bookings and to slot availability immediately.

### Implementation

- AdminController.workingHours/updateWorkingHours/schedule
- ScheduleService

## FR-18 Maintenance and Blocked Time

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE) |
| **Description** | Staff block one pitch or the whole facility for MAINTENANCE or BLOCKED time; HOLIDAY always applies to the whole facility. If the period overlaps open bookings, the request is refused unless staff ask to cancel them, in which case the bookings are cancelled and the customers notified. Blocks can be listed and removed. |

### Preconditions

- The staff member is signed in with MANAGE_SCHEDULE to create or remove blocks, or VIEW_SCHEDULE to list them.

### Business rules

- Start and end are required. End must be after start and after now. The exact duration cannot exceed 31 days. Closure times do not have to align to the reservation slot grid.
- MAINTENANCE and BLOCKED may specify an existing pitch or apply to the whole facility. HOLIDAY cannot name a pitch.
- The reason must have 3–300 characters after trimming.

### Implementation

- AdminController blocked-time endpoints
- ScheduleService.createBlock/deleteBlock/blocks/validateBlock

## FR-19 Payments

| Field | Value |
|---|---|
| **Actor(s)** | Customer, Administrator, Employee (CONFIRM_PAYMENTS) |
| **Description** | No online payment is used. Every booking starts with an UNPAID payment for cash at the facility. A customer may report a manual bank transfer (status PENDING_VERIFICATION). Only staff can confirm a payment as PAID (cash or verified transfer) and record a refund for a paid booking that was cancelled or rejected. |

### Preconditions

- A booking with its payment record exists.

### Business rules

- Transfer note 4-300 characters; only an UNPAID payment can be reported.
- Confirmation only for PENDING, CONFIRMED or COMPLETED bookings and not twice (HTTP 409 ALREADY_PAID).
- Refund only for PAID payments of CANCELLED or REJECTED bookings.
- Customers can never mark a payment as paid (HTTP 403).

### Implementation

- CustomerController.reportPayment
- AdminController payment endpoints
- PaymentService

## FR-20 Reports

| Field | Value |
|---|---|
| **Actor(s)** | Administrator, Employee (VIEW_REPORTS) |
| **Description** | Management reports for a chosen period: totals (bookings, effective bookings, completed, cancelled, rejected, cancellation rate, revenue from paid payments, booked hours, new and active customers), a daily, weekly or monthly trend, top pitches, utilisation per pitch (booked hours versus available hours) and customer activity, plus a CSV export of the bookings. |

### Preconditions

- The staff member is signed in with VIEW_REPORTS.

### Business rules

- Both dates are required; end not before start; at most 366 days.
- Revenue counts only PAID payments; refunded payments count as 0.
- CSV values are escaped and protected against spreadsheet formula injection.

### Implementation

- AdminController.report/exportCsv
- ReportService
