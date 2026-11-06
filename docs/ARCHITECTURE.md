# Architecture

The Football Pitch Management System is a single Spring Boot application that serves both a JSON REST API and the static
customer and administration web pages. It needs only a JDK and a PostgreSQL server to run.

## Technology stack

| Layer | Technology |
|---|---|
| Language / runtime | Java 21 |
| Framework | Spring Boot 3.5.7 (Web, Security, Data JPA, Validation) |
| Persistence | Hibernate / JPA, Flyway migrations |
| Database | PostgreSQL (production), H2 in PostgreSQL mode (automated tests) |
| Security | Spring Security, stateless JWT (jjwt, HS256), BCrypt password hashing |
| Frontend | HTML5, CSS3, vanilla JavaScript (`fetch` API), no build step |
| Build | Apache Maven via the Maven wrapper (`mvnw` / `mvnw.cmd`) |
| Testing | JUnit 5, Mockito, Spring MockMvc, Cucumber 7 (Gherkin), JaCoCo |

## Layered design

```
Browser (customer portal, admin portal)            src/main/resources/static
        |  JSON over HTTP, Authorization: Bearer <JWT>
        v
JwtAuthenticationFilter + Spring Security          com.fpms.security, com.fpms.config.SecurityConfig
        |  role and permission checks (@PreAuthorize, @perm.check)
        v
REST controllers                                   com.fpms.web
        |  DTO records in / out (com.fpms.dto)
        v
Services (all business rules, transactions)        com.fpms.service
        |
        v
Spring Data JPA repositories                       com.fpms.repository
        |
        v
PostgreSQL (schema managed by Flyway)              src/main/resources/db/migration
```

* **Controllers** are thin: they bind request parameters, read the authenticated principal and delegate to a service.
* **Services** own validation, business rules, transactions, auditing and notifications. Validation rules shared by
  several services live in `ValidationRules`; booking policy values (durations, lead time, horizon, cancellation
  deadline) are loaded from the `system_settings` table into a `BookingPolicy`.
* **Repositories** are Spring Data interfaces. Booking-critical queries (`findByIdForUpdate`, overlap detection) are
  explicit JPQL queries.
* **Errors** are raised as `ApiException` (status + machine-readable code + message + optional field errors) and
  converted to one JSON format by `GlobalExceptionHandler`. Stack traces and internal messages are never returned.
* **Time** is obtained from an injected `java.time.Clock`, so tests can freeze "now".

## Packages

| Package | Contents |
|---|---|
| `com.fpms.config` | Security filter chain, application properties, web/static configuration, clock bean, demo data seeder |
| `com.fpms.domain` | JPA entities (`User`, `Pitch`, `Booking`, `Payment`, ...) and enums (roles, permissions, statuses) |
| `com.fpms.dto` | Request/response records grouped by area (`AuthDtos`, `PitchDtos`, `BookingDtos`, `AdminDtos`, `ReportDtos`) |
| `com.fpms.exception` | `ApiException`, `GlobalExceptionHandler` |
| `com.fpms.repository` | Spring Data repositories |
| `com.fpms.security` | JWT creation/validation, token revocation, authentication filter, permission evaluator |
| `com.fpms.service` | Business services (auth, profile, pitches, availability, pricing, bookings, payments, schedule, reports, settings, notifications, audit) |
| `com.fpms.web` | `AuthController`, `PublicController`, `CustomerController`, `AdminController` |

## Key flows

### Creating a booking (FR-08, FR-09, FR-10)

1. `POST /api/bookings` reaches `BookingService.create` inside one database transaction.
2. The pitch row is locked with `SELECT ... FOR UPDATE` (`PitchRepository.findByIdForUpdate`, pessimistic write lock).
   Concurrent requests for the same pitch are therefore serialised.
3. `AvailabilityService` checks the policy (duration range and step, slot alignment, lead time, booking horizon),
   facility working hours, pitch opening hours, blocked/maintenance periods and overlapping active bookings.
4. `PricingService` prices the booking in 30-minute segments, applying every active pricing rule (weekend, peak hour,
   promotion) that matches each segment.
5. The booking (status `PENDING`, or `CONFIRMED` when auto-confirm is enabled) and an `UNPAID` payment record are
   stored, a unique reference `FP-yyMMdd-XXXXX` is generated, a notification is sent and an audit entry written.
6. On PostgreSQL the exclusion constraint `ex_bookings_no_overlap` rejects any overlapping active booking that might
   bypass the application checks; the resulting `DataIntegrityViolationException` is returned as HTTP 409.

### Authentication

`POST /api/auth/login` verifies the BCrypt hash, enforces the lockout policy and returns a signed JWT. Every API request
passes through `JwtAuthenticationFilter`, which validates the signature, expiry and revocation list and then reloads the
user so that disabled accounts and changed roles take effect immediately. See [SECURITY.md](SECURITY.md).

## Frontend

The pages under `src/main/resources/static` call the API with `fetch` and keep the JWT in `localStorage` (shared helpers in `js/core.js`).

| Page | Purpose |
|---|---|
| `index.html` | Landing page with featured pitches and facility information |
| `pitches.html` | Browse, search and filter pitches |
| `pitch.html` | Pitch details, images, daily slot availability, live price quote and booking |
| `booking.html` | Booking confirmation / details by reference |
| `account.html` | Profile, password change, booking history, cancellation, notifications |
| `login.html`, `register.html` | Authentication |
| `admin/index.html` | Administration portal (dashboard, pitches, bookings, schedule, blocked times, payments, customers, employees, pricing, reports, settings, audit log) |

A strict Content-Security-Policy (`script-src 'self'`) is sent, so all JavaScript lives in separate files and no inline
scripts are used.
