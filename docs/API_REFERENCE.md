# API Reference

Base URL: `http://localhost:8080`. All request and response bodies are JSON; dates use ISO-8601
(`2026-11-14`, `19:00`, `2026-11-14T19:00:00`).

Authenticated endpoints require the header `Authorization: Bearer <token>` with the token returned by
`/api/auth/login` or `/api/auth/register`.

## Error format

Every error uses the same body:

```json
{
  "timestamp": "2026-11-06T18:11:02",
  "status": 409,
  "error": "Conflict",
  "code": "SLOT_UNAVAILABLE",
  "message": "The selected time overlaps an existing reservation",
  "fieldErrors": {}
}
```

| Status | Typical codes |
|---|---|
| 400 Bad Request | `VALIDATION_FAILED` (see `fieldErrors`), `MALFORMED_REQUEST`, `CREDENTIALS_REQUIRED`, `INVALID_DURATION`, `INVALID_START_TIME`, `FILE_REQUIRED`, `UNSUPPORTED_FILE_TYPE`, `NO_CHANGES` |
| 401 Unauthorized | `UNAUTHORIZED` (missing/invalid/expired/revoked token, wrong credentials) |
| 403 Forbidden | `FORBIDDEN` (role or permission missing) |
| 404 Not Found | `NOT_FOUND` (also returned for another customer's booking) |
| 409 Conflict | `EMAIL_IN_USE`, `SLOT_UNAVAILABLE`, `SLOT_BLOCKED`, `INVALID_STATUS_TRANSITION`, `ALREADY_PAID`, `PAYMENT_NOT_UNPAID`, `PAYMENT_NOT_PAID`, `PAYMENT_REFUNDED`, `BLOCK_CONFLICTS_WITH_BOOKINGS`, `PITCH_HAS_UPCOMING_BOOKINGS`, `PITCH_HAS_HISTORY`, `DATA_CONFLICT` |
| 413 Payload Too Large | `FILE_TOO_LARGE` |
| 422 Unprocessable Entity | `BOOKING_IN_PAST`, `BEYOND_HORIZON`, `FACILITY_CLOSED`, `OUTSIDE_OPERATING_HOURS`, `PITCH_INACTIVE`, `CANCELLATION_DEADLINE_PASSED`, `BOOKING_NOT_STARTED`, `BOOKING_NOT_PAYABLE`, `BOOKING_STILL_ACTIVE`, `TOO_MANY_IMAGES`, `CANNOT_DEACTIVATE_SELF` |
| 423 Locked | `ACCOUNT_LOCKED` (5 failed logins, 15 minutes) |

## Authentication (`/api/auth`)

| Method | Path | Access | Body / parameters | Result |
|---|---|---|---|---|
| POST | `/api/auth/register` | Public | `{fullName, email, phone, password, confirmPassword}` | 201 `{token, expiresInSeconds, user}` |
| POST | `/api/auth/login` | Public | `{email, password}` | 200 `{token, expiresInSeconds, user}` |
| POST | `/api/auth/logout` | Authenticated | - | 204; the token is revoked |
| GET | `/api/auth/me` | Authenticated | - | Current user |

## Public catalogue

| Method | Path | Parameters | Result |
|---|---|---|---|
| GET | `/api/pitches` | optional `q`, `date`, `startTime`, `duration`, `minPrice`, `maxPrice`, `size`, `surface`, `onlyAvailable` | Active pitches sorted by name |
| GET | `/api/pitches/{id}` | - | Pitch details, images, facilities, applicable pricing rules |
| GET | `/api/pitches/{id}/availability` | `date` | Opening hours of that day (`open` = false when closed) and its slots with status AVAILABLE, BOOKED, BLOCKED or PAST and price |
| GET | `/api/pitches/{id}/quote` | `date`, `startTime`, `duration` | Price breakdown (base, adjustment, total, applied rules, currency) |
| GET | `/api/public/info` | - | Facility name/contact, booking policy, sizes, surfaces, facilities, working hours per weekday (`workingHours`: `day`, `open`, `openTime`, `closeTime`) |

## Customer

| Method | Path | Body / parameters | Result |
|---|---|---|---|
| GET | `/api/profile` | - | Profile |
| PUT | `/api/profile` | `{fullName, phone, city, dateOfBirth, preferredPosition}` | Updated profile |
| PUT | `/api/profile/password` | `{currentPassword, newPassword, confirmPassword}` | 200 `{message}` |
| POST | `/api/bookings` | `{pitchId, date, startTime, durationMinutes, notes}` (CUSTOMER role) | 201 booking with reference and price |
| GET | `/api/bookings/my` | optional `scope` = UPCOMING, PAST, CANCELLED or ALL (default) | Own bookings |
| GET | `/api/bookings/{reference}` | - | Own booking |
| POST | `/api/bookings/{reference}/cancel` | `{reason}` (optional) | Cancelled booking |
| POST | `/api/bookings/{reference}/payment` | `{note}` - transfer reference | Payment in PENDING_VERIFICATION |
| GET | `/api/notifications` | - | Own notifications, newest first |
| GET | `/api/notifications/unread-count` | - | `{count}` |
| POST | `/api/notifications/{id}/read` | - | Marks one as read |
| POST | `/api/notifications/read-all` | - | Marks all as read, returns `{updated}` |

## Administration (`/api/admin`, roles ADMIN or EMPLOYEE)

"ADMIN" means administrator only; a permission name means administrators and employees holding that permission.

| Method | Path | Access | Notes |
|---|---|---|---|
| GET | `/dashboard` | VIEW_BOOKINGS | `totalPitches`, `activePitches`, `totalBookings`, `todaysBookings`, `upcomingBookings`, `pendingBookings`, `confirmedBookings`, `completedBookings`, `cancelledBookings`, `rejectedBookings`, `paymentsAwaitingVerification`, `totalCustomers`, `revenue` (sum of PAID payments), `currency`, `todaysSchedule`, `recentBookings` |
| GET | `/pitches`, `/pitches/{id}` | Staff | Includes inactive pitches |
| POST / PUT | `/pitches`, `/pitches/{id}` | ADMIN | `PitchRequest` (name, description, location, size, surface, capacity, hourlyPrice, openTime, closeTime, facilities, active) |
| PATCH | `/pitches/{id}/status` | ADMIN | `{enabled}` activate / deactivate |
| DELETE | `/pitches/{id}` | ADMIN | Refused when the pitch has upcoming bookings or booking history (deactivate it instead) |
| POST | `/pitches/{id}/images` | ADMIN | multipart `file` (JPEG/PNG/WEBP, max 5 MB), optional `caption` |
| DELETE | `/pitches/{id}/images/{imageId}` | ADMIN | |
| GET | `/bookings` | VIEW_BOOKINGS | `q`, `from`, `to`, `pitchId`, `status`, `page`, `size` |
| GET | `/bookings/{id}` | VIEW_BOOKINGS | |
| POST | `/bookings/{id}/confirm` | MANAGE_BOOKINGS | PENDING -> CONFIRMED |
| POST | `/bookings/{id}/reject` | MANAGE_BOOKINGS | `{reason}`; PENDING -> REJECTED |
| POST | `/bookings/{id}/cancel` | MANAGE_BOOKINGS | `{reason}`; no deadline for staff |
| POST | `/bookings/{id}/complete` | MANAGE_BOOKINGS | CONFIRMED -> COMPLETED after start time |
| POST | `/bookings/{id}/reschedule` | MANAGE_BOOKINGS | `{date, startTime, durationMinutes}` with full availability checks |
| GET | `/payments` | CONFIRM_PAYMENTS | optional `status` |
| POST | `/payments/{id}/confirm` | CONFIRM_PAYMENTS | `{method, note}` -> PAID |
| POST | `/payments/{id}/refund` | CONFIRM_PAYMENTS | `{reason}`; only for cancelled/rejected bookings |
| GET | `/schedule` | VIEW_SCHEDULE | `from`, `to`, optional `pitchId`; bookings and blocks as events |
| GET / PUT | `/working-hours` | VIEW_SCHEDULE / MANAGE_SCHEDULE | Seven day entries |
| GET | `/blocked-times` | VIEW_SCHEDULE | optional `from`, `to` |
| POST | `/blocked-times` | MANAGE_SCHEDULE | `{pitchId?, type, start, end, reason, cancelConflicting}` |
| DELETE | `/blocked-times/{id}` | MANAGE_SCHEDULE | |
| GET | `/customers`, `/customers/{id}` | VIEW_CUSTOMERS | optional `q` |
| PATCH | `/customers/{id}/status` | ADMIN | `{enabled}` |
| GET / POST | `/employees` | ADMIN | `EmployeeRequest` (fullName, email, phone, password, role, jobTitle, permissions) |
| PUT | `/employees/{id}` | ADMIN | `EmployeeUpdateRequest` |
| PATCH | `/employees/{id}/status` | ADMIN | `{enabled}`; cannot deactivate yourself |
| GET / POST | `/pricing-rules` | ADMIN | `PricingRuleRequest` (name, type, pitchId?, days, startTime, endTime, validFrom, validTo, percentChange, active) |
| PUT / DELETE | `/pricing-rules/{id}` | ADMIN | |
| GET | `/reports` | VIEW_REPORTS | `from`, `to`, `granularity` (DAILY / WEEKLY / MONTHLY) |
| GET | `/reports/export.csv` | VIEW_REPORTS | `from`, `to`; CSV download |
| GET / PUT | `/settings` | ADMIN | `{values: {key: value}}` |
| POST | `/announcements` | ADMIN | `{title, message}` notification to all customers |
| GET | `/audit-logs` | ADMIN | Most recent audit entries |

## Example session (PowerShell)

```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
    -ContentType 'application/json' -Body '{"email":"ahmad@example.com","password":"Customer@123"}'
$h = @{ Authorization = "Bearer $($login.token)" }
Invoke-RestMethod -Uri "http://localhost:8080/api/pitches?size=FIVE_A_SIDE"
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/bookings -Headers $h -ContentType 'application/json' `
    -Body '{"pitchId":1,"date":"2026-11-20","startTime":"18:00","durationMinutes":90}'
```
