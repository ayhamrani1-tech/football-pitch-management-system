# Football Pitch Management System

**Project Report: Requirements, Design, Implementation and Testing**

- **Course:** [Course name and code - e.g. Software Engineering / Software Testing]
- **University:** [University name]
- **Department:** [Faculty / Department]
- **Instructor:** [Instructor name]
- **Submission date:** [Submission date]
- **Team members:** [Student name 1 - Student ID]; [Student name 2 - Student ID]; [Student name 3 - Student ID]

_Results generated from the automated test run executed 2026-11-06 18:57._

## Table of Contents

_The PDF and DOCX versions contain a paginated table of contents._

## 1. Introduction

### 1.1 Purpose of this report

This report documents the Football Pitch Management System developed for the Software Engineering course: its requirements, architecture, database, implementation and the evidence that it works. For each of the twenty functional requirements it gives a full behaviour-driven (BDD) description with executable Gherkin scenarios, followed by four test design tables: equivalence partitioning (EP), two-value boundary value analysis (2-BVA), statement coverage and branch coverage. Every Actual Output and every Pass/Fail value was produced by the automated test run described in the Testing Methodology chapter, and every screenshot was taken from the running application; nothing was entered by hand.

### 1.2 Scope of the system

The system is a complete web application for a football facility with two portals. The **customer portal** supports registration, login, profile management, browsing and searching pitches, viewing pitch details and free time slots, price quotes, reservations with a unique reference, cancellation, booking history and notifications. The **administration portal** supports a dashboard, pitch management with images, booking request handling, working hours and calendar, maintenance and blocked time, customers, employees with roles and permissions, pricing rules, payments and reports. Payments are made **in cash at the facility** or by a manual bank transfer that staff confirm; there is no online payment.

### 1.3 Structure of the report

The report first states the problem, the objectives and the functional and non-functional requirements, then describes the architecture, the database (with its entity-relationship diagram), the most important implementation decisions and screenshots of the working application. The testing part explains the methodology and then presents, requirement by requirement, the BDD description followed by the EP, 2-BVA, statement and branch coverage tables. It ends with the actual results of the test run, the JaCoCo coverage, the limitations and the conclusion.

### 1.4 Conventions

- Tables are numbered per requirement: Table N-1 (EP), N-2 (2-BVA), N-3 (statement coverage) and N-4 (branch coverage) for Requirement #N.
- Test case identifiers follow the pattern EP-NN-xx, BVA-NN-xx, SC-NN-xx and BC-NN-xx where NN is the requirement number.
- A test case **passes** when the actual output equals the expected output (HTTP status, error code and any additional assertion for black-box cases; the exact returned value or thrown error for white-box cases).
- A test case that was not executed is shown as **Not Run**. In the reported run every designed test case was executed.
- All dates are relative to the fixed test clock: Monday 9 November 2026, 08:00 (local facility time).

## 2. Problem Statement

Small and medium football facilities typically take reservations by telephone, messaging apps and a paper or spreadsheet calendar. This causes recurring problems:

- **Double bookings:** two staff members (or a staff member and a walk-in customer) promise the same pitch for overlapping times, because nobody sees the other's reservation in time.
- **No self-service:** customers cannot see which slots are free or what a slot costs; they have to call during opening hours and wait for an answer.
- **Inconsistent prices:** weekend, evening and promotional prices are applied from memory, so customers are charged differently for the same slot.
- **Lost money and disputes:** cash and bank transfers are not linked to a reservation, so it is unclear which bookings were paid, refunded or still owed.
- **No overview for management:** owners cannot see utilisation, revenue per pitch or cancellation rates without manual counting.
- **Unclear responsibilities:** every employee can change everything, and there is no record of who confirmed, rejected or moved a booking.

The facility therefore needs a web system that makes availability visible to customers in real time, prevents overlapping reservations even under concurrent requests, calculates prices consistently, links every payment to its booking, gives staff a controlled administration portal with role-based permissions and an audit trail, and produces reports from the recorded data.

## 3. Objectives

### 3.1 Project objectives

- Provide a customer portal for registration, login, browsing and filtering pitches, viewing live availability and prices, booking, cancelling and following the booking history.
- Provide an administration portal with a dashboard calculated from the database, pitch, booking, schedule, blocked-time, customer, employee, pricing, payment, settings and report management.
- Guarantee that no two active reservations of the same pitch overlap, including when requests arrive at the same moment.
- Calculate prices per 30-minute segment from the base rate and the active pricing rules, and show the same price in the quote, the booking and the payment.
- Support only the payment methods that really exist (cash at the facility and manual bank transfer) with explicit payment statuses.
- Enforce authentication and role/permission checks on the server for every protected operation.
- Store all data persistently in PostgreSQL with a versioned schema.

### 3.2 Quality and testing objectives

- Specify every functional requirement with executable BDD scenarios (Given / When / Then).
- Design black-box test cases with equivalence partitioning and 2-value boundary value analysis, and white-box test cases for statement and branch coverage, for all twenty requirements.
- Reach at least 80% line coverage and 75% branch coverage measured by JaCoCo, enforced by the build.
- Verify complete customer and administrator journeys end to end over real HTTP, and the booking engine's edge cases (overlaps, adjacency, closed days, maintenance, concurrency).
- Report only results that were actually produced by an executed test run.

## 4. Functional Requirements

The twenty functional requirements below were derived from the problem statement. Requirements FR-01 to FR-13 belong to the customer portal and FR-14 to FR-20 to the administration portal. The full BDD description of every requirement (actors, preconditions, business rules, Gherkin scenarios) is given in the requirement chapters of the testing part.

**Functional requirements and number of designed test cases**

| ID | Requirement | Actor(s) | Black-box cases | White-box cases | BDD scenarios |
|---|---|---|---|---|---|
| FR-01 | User Registration | Visitor | 20 | 30 | 6 |
| FR-02 | Login and Logout | Customer, Employee, Administrator | 12 | 27 | 5 |
| FR-03 | Manage Customer Profile | Customer | 18 | 23 | 6 |
| FR-04 | Browse Available Pitches | Visitor, Customer | 10 | 11 | 5 |
| FR-05 | Search and Filter Pitches | Visitor, Customer | 18 | 23 | 6 |
| FR-06 | View Pitch Details | Visitor, Customer, Administrator | 10 | 10 | 4 |
| FR-07 | View Available Time Slots | Visitor, Customer | 11 | 15 | 5 |
| FR-08 | Create a Reservation | Customer | 21 | 28 | 8 |
| FR-09 | Calculate Booking Price | Visitor, Customer, Administrator | 19 | 37 | 4 |
| FR-10 | Prevent Overlapping Reservations | System | 15 | 12 | 6 |
| FR-11 | View Booking History | Customer | 12 | 13 | 4 |
| FR-12 | Cancel a Booking | Customer | 13 | 14 | 6 |
| FR-13 | Notifications | Customer, Administrator | 17 | 16 | 5 |
| FR-14 | Administrator Login and Role-Based Access Control | Administrator, Employee | 16 | 28 | 6 |
| FR-15 | Manage Pitches | Administrator | 24 | 40 | 6 |
| FR-16 | Manage Booking Requests | Administrator, Employee (MANAGE_BOOKINGS / VIEW_BOOKINGS) | 19 | 25 | 6 |
| FR-17 | Working Hours and Schedules | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) | 16 | 22 | 6 |
| FR-18 | Maintenance and Blocked Time | Administrator, Employee (MANAGE_SCHEDULE) | 18 | 21 | 6 |
| FR-19 | Payments | Customer, Administrator, Employee (CONFIRM_PAYMENTS) | 15 | 24 | 6 |
| FR-20 | Reports | Administrator, Employee (VIEW_REPORTS) | 12 | 17 | 5 |

**Short description of each functional requirement**

| ID | Description |
|---|---|
| FR-01 | A visitor creates a customer account by entering a full name, an email address, a phone number, a password and the password confirmation. The system validates every field, stores the password as a BCrypt hash, creates an empty customer profile, sends a welcome notification and signs the new customer in by returning a JWT access token. |
| FR-02 | A registered user signs in with email and password and receives a signed JWT (HMAC-SHA256, configurable lifetime of 480 minutes by default) containing the user id, role and a unique token id. Wrong credentials produce one generic message so that the existence of an account is not revealed. After five consecutive failures the account is locked for 15 minutes. Logging out revokes the token id so that the same token can no longer be used. |
| FR-03 | A signed-in customer views the profile (account details plus total bookings, upcoming bookings and unread notifications), updates name, phone, city, date of birth and preferred position, and changes the password after confirming the current one. |
| FR-04 | Anyone can list the active pitches of the facility with name, size, surface, capacity, hourly price, opening hours, facilities, cover image and a short description. When a date is supplied the list shows how many free slots each pitch has that day and, optionally, only pitches that still have free slots. |
| FR-05 | The pitch list can be narrowed by free text (name, location or description), pitch size, surface type, minimum and maximum hourly price, and by a requested date, start time and duration so that only pitches free at that time are returned. |
| FR-06 | The pitch details page shows the full description, location, size, surface, capacity, hourly price, facilities, the image gallery, the weekly opening schedule (pitch hours intersected with facility working hours) and the pricing rules that can apply to the pitch. |
| FR-07 | For a chosen pitch and date the system returns every 30-minute slot between the effective opening and closing time with its status (AVAILABLE, BOOKED, BLOCKED or PAST), the hourly rate of the slot after pricing rules and, for blocked slots, the reason. |
| FR-08 | A signed-in customer reserves a pitch by choosing date, start time and duration (and optional notes). The system validates the request against the booking policy, locks the pitch row, re-checks availability, calculates the price, stores the booking with a unique reference (FP-yyMMdd-XXXXX) and an UNPAID cash payment record, and notifies the customer. The booking is PENDING until staff confirm it, or CONFIRMED immediately when auto-confirm is enabled. |
| FR-09 | The price of a reservation is calculated per 30-minute segment from the pitch hourly rate. For every segment the percentages of all applicable active pricing rules (weekend, peak hour, promotion; global or pitch-specific, optionally limited by days, time window and validity dates) are added and applied. The total is never negative and is rounded half-up to two decimals. Customers can request a quote before booking; administrators manage the pricing rules. |
| FR-10 | The system guarantees that a pitch is never reserved twice for overlapping time. Booking creation and rescheduling take a pessimistic write lock on the pitch row, then search for overlapping active bookings and blocked periods inside the same transaction. On PostgreSQL an exclusion constraint (btree_gist, tsrange [start, end)) rejects any overlapping active booking even if the application check were bypassed. |
| FR-11 | A signed-in customer lists the own reservations filtered by scope (ALL, UPCOMING, PAST, CANCELLED) and opens a single booking by reference with its payment information. Bookings of other customers are never revealed. |
| FR-12 | A customer cancels an own PENDING or CONFIRMED booking up to the cancellation deadline (24 hours before the start) with an optional reason. The slot is released immediately and a cancellation notification is created. |
| FR-13 | Customers receive in-app notifications when they register and when a booking is created, confirmed, rejected, cancelled, rescheduled or completed, and when a payment is confirmed or refunded. Customers list notifications, see the unread count and mark one or all as read. Administrators broadcast announcements to all active customers. |
| FR-14 | Staff sign in through the same secure login. Every administration endpoint is protected by role and permission checks: ADMIN has every permission; EMPLOYEE accounts hold an explicit subset of VIEW_BOOKINGS, MANAGE_BOOKINGS, CONFIRM_PAYMENTS, VIEW_SCHEDULE, MANAGE_SCHEDULE, VIEW_CUSTOMERS and VIEW_REPORTS; CUSTOMER accounts cannot use administration functions. Administrators create, update, enable and disable employee accounts. |
| FR-15 | The administrator creates, edits, activates, deactivates and deletes pitches and manages their images (PNG, JPEG or WEBP up to 5 MB, verified by file signature). |
| FR-16 | Staff search and filter reservations (reference, customer, pitch, status, date range, paging), confirm or reject pending requests, cancel bookings on behalf of the facility, mark bookings that took place as completed, and reschedule bookings to a free slot with automatic re-pricing. Customers are notified of every change. |
| FR-17 | Staff maintain the facility working hours for each weekday (open or closed, opening and closing time) and view a day, week or month calendar of bookings and blocked periods, optionally filtered by pitch. |
| FR-18 | Staff block a pitch for MAINTENANCE or a private event (BLOCKED), or close the whole facility for a HOLIDAY. If the period overlaps active bookings the request is refused unless staff ask to cancel them, in which case the bookings are cancelled and the customers notified. Blocks can be listed and removed. |
| FR-19 | No online payment is used. Every booking starts with an UNPAID payment for cash at the facility. A customer may report a manual bank transfer (status PENDING_VERIFICATION). Only staff can confirm a payment as PAID (cash or verified transfer) and record a refund for a paid booking that was cancelled or rejected. |
| FR-20 | Management reports for a chosen period: totals (bookings, effective bookings, completed, cancelled, rejected, cancellation rate, revenue from paid payments, booked hours, new and active customers), a daily, weekly or monthly trend, top pitches, utilisation per pitch (booked hours versus available hours) and customer activity, plus a CSV export of the bookings. |

## 5. Non-Functional Requirements

The non-functional requirements and the way each one was verified are listed below. Where a property was not measured, the table says so instead of claiming a result.

**Non-functional requirements**

| ID | Category | Requirement | How it is met and verified |
|---|---|---|---|
| NFR-01 | Security | Passwords are stored as BCrypt hashes; protected endpoints require a valid JWT; every administration operation checks role and permission on the server. | SecurityConfig, @PreAuthorize permission checks. Verified by the FR-02 and FR-14..FR-20 black-box tests (401 without token, 403 with insufficient role) and the RBAC steps of UserJourneyEndToEndTest. |
| NFR-02 | Security | Accounts are locked for 15 minutes after five consecutive failed logins; logout revokes the token. | AuthService, TokenRevocationService. Verified by the FR-02 BVA cases (4 vs 5 failures) and the logout step of the end-to-end customer journey. |
| NFR-03 | Integrity | Two active bookings of the same pitch never overlap, also under concurrent requests. | Pessimistic row lock, overlap query and PostgreSQL exclusion constraint. Verified by BookingEngineEdgeCaseTest (overlap matrix, 6 concurrent threads), the FR-10 concurrency test and a manual concurrency test on PostgreSQL. |
| NFR-04 | Reliability | All data is stored persistently and survives an application restart. | PostgreSQL 18 with Flyway-versioned schema. Verified manually: a booking created through the UI was still present with the same status, price and notes after restarting the application. |
| NFR-05 | Usability | Pages are usable on desktop and mobile widths; errors are shown as readable messages, not stack traces. | Responsive CSS (breakpoints at 1000 px and 720 px) and a uniform JSON error body. Checked in the browser (no horizontal overflow at the tested widths); not measured with users. |
| NFR-06 | Maintainability | Layered architecture, business rules only in services, typed DTOs, schema migrations. | Package structure in the Architecture chapter; enforced coverage thresholds keep the code under test. |
| NFR-07 | Testability | Line coverage >= 80% and branch coverage >= 75%. | JaCoCo check in mvn verify fails the build below the thresholds; see the JaCoCo chapter for the measured values. |
| NFR-08 | Portability | Runs on Windows with Java 21 and PostgreSQL; no platform-specific code. | Windows .bat scripts plus the Maven wrapper; tests run on H2 in PostgreSQL mode. |
| NFR-09 | Performance | Interactive pages respond without noticeable delay for a single facility. | Not measured: no load or performance test was executed. The full automated suite runs in minutes on a laptop. |
| NFR-10 | Auditability | Staff actions on bookings, payments, pitches, users and settings are recorded. | AuditService writes audit_logs rows; visible in the administration portal (Audit log). |

## 6. System Overview and Architecture

### 6.1 Technology stack

**Technology stack**

| Layer | Technology | Purpose |
|---|---|---|
| Language / runtime | Java 21 (Eclipse Temurin) | Backend implementation |
| Framework | Spring Boot 3.5.7 (Web, Security, Data JPA, Validation) | REST API, dependency injection, transactions |
| Security | Spring Security, JWT (jjwt 0.12.6, HS256), BCrypt | Stateless authentication, password hashing, RBAC |
| Persistence | Hibernate / JPA, Flyway migrations | Object-relational mapping, versioned schema |
| Database | PostgreSQL 18 (production), H2 2.x in PostgreSQL mode (tests) | Relational storage |
| Frontend | HTML5, CSS3, vanilla JavaScript (fetch API) | Customer portal and administration portal |
| Build | Apache Maven (wrapper mvnw) | Build, dependency management, test execution |
| Testing | JUnit 5, Mockito, Spring MockMvc, Cucumber 7.20 (Gherkin) | Unit, API and BDD tests |
| Coverage | JaCoCo 0.8.12 | Line and branch coverage with enforced thresholds |
| Version control | Git, GitHub (private repository) | Source control and submission |

### 6.2 Layered architecture

The backend follows a classic layered architecture. Browser pages call the REST API with JSON. A security filter authenticates the JWT on every request before the controllers run. Controllers only translate HTTP to service calls; all business rules live in the service layer, which runs inside database transactions and uses Spring Data repositories for persistence. Errors are raised as typed business exceptions and converted to a uniform JSON error body (HTTP status, error code, message and field errors) by a global exception handler.

```
Browser (customer portal, admin portal)
        |  HTTPS / JSON
JwtAuthenticationFilter + Spring Security (roles, permissions)
        |
REST controllers (Public, Auth, Customer, Admin)
        |
Services (business rules, transactions)
        |
Spring Data JPA repositories (Hibernate, Flyway)
        |
PostgreSQL (production) / H2 PostgreSQL mode (tests)
```

_Figure 1: Layered architecture of the Football Pitch Management System_

### 6.3 Package structure

**Backend packages (com.fpms)**

| Package | Responsibility | Main classes |
|---|---|---|
| web | REST controllers (public, auth, customer, admin) | PublicController, AuthController, CustomerController, AdminController |
| service | Business rules, validation, pricing, availability, reports | BookingService, PricingService, AvailabilityService, PitchService, ScheduleService, PaymentService, ReportService, AuthService, ProfileService, NotificationService, UserAdminService, SettingsService |
| security | JWT issuing and validation, permissions, logout revocation | JwtService, JwtAuthenticationFilter, PermissionService, TokenRevocationService, AppUserPrincipal |
| domain | JPA entities and enumerations | User, Pitch, Booking, Payment, PricingRule, BlockedTime, WorkingHours, Notification, AuditLog, SystemSetting |
| repository | Spring Data JPA repositories with custom queries and row locks | BookingRepository, PitchRepository, PaymentRepository, ... |
| dto | Request and response records | AuthDtos, BookingDtos, PitchDtos, AdminDtos, ReportDtos |
| config | Security, web, clock, properties and demo data | SecurityConfig, CoreConfig, WebConfig, AppProperties, DemoDataSeeder |
| exception | Business exception and global error mapping | ApiException, GlobalExceptionHandler |

### 6.4 Security design

- Passwords are stored only as BCrypt hashes; the plain password is never logged or returned.
- Login returns a signed JWT (HS256) with the user id, role and a unique token id (jti); tokens expire after a configurable lifetime (480 minutes by default, 60 minutes in the test profile).
- Logout stores the token id in a revocation list until the token would have expired; revoked tokens are rejected.
- Five consecutive failed logins lock the account for 15 minutes; deactivated users cannot log in and their existing tokens stop working.
- Role-based access control: CUSTOMER, EMPLOYEE and ADMIN roles plus seven fine-grained staff permissions checked on every administration endpoint.
- Uploaded images are validated by size and by their binary signature (PNG, JPEG, WEBP), stored under generated names, and served read-only.
- CSV exports neutralise spreadsheet formulas; all responses use a uniform error format that never exposes stack traces.
- Secrets (database password, JWT secret) are read from environment variables or a git-ignored local configuration file.

### 6.5 Main REST endpoints

**Representative REST API endpoints**

| Method and path | Purpose | Access |
|---|---|---|
| POST /api/auth/register | Create a customer account (FR-01) | Public |
| POST /api/auth/login, /logout; GET /me | Sign in, sign out, current user (FR-02) | Public / signed in |
| GET, PUT /api/profile; PUT /api/profile/password | View and update profile, change password (FR-03) | Signed in |
| GET /api/pitches?q,size,surface,minPrice,maxPrice,date,startTime,duration | Browse, search and filter pitches (FR-04, FR-05) | Public |
| GET /api/pitches/{id} | Pitch details (FR-06) | Public |
| GET /api/pitches/{id}/availability?date | Time slots for a day (FR-07) | Public |
| GET /api/pitches/{id}/quote | Price quote (FR-09) | Public |
| POST /api/bookings; GET /api/bookings/my | Create a reservation, booking history (FR-08, FR-11) | Customer |
| POST /api/bookings/{ref}/cancel, /payment | Cancel, report a transfer (FR-12, FR-19) | Customer |
| GET /api/notifications; POST .../read-all | Notifications (FR-13) | Signed in |
| GET /api/admin/dashboard | Statistics (FR-14) | Staff |
| /api/admin/pitches[/{id}[/status\|/images]] | Manage pitches and images (FR-15) | Admin |
| /api/admin/bookings[/{id}/confirm\|reject\|cancel\|complete\|reschedule] | Manage booking requests (FR-16) | VIEW/MANAGE_BOOKINGS |
| /api/admin/working-hours, /api/admin/schedule | Working hours, calendar (FR-17) | VIEW/MANAGE_SCHEDULE |
| /api/admin/blocked-times | Maintenance and blocked time (FR-18) | MANAGE_SCHEDULE |
| /api/admin/payments[/{id}/confirm\|refund] | Payments (FR-19) | CONFIRM_PAYMENTS |
| GET /api/admin/reports, /reports/export.csv | Reports and CSV export (FR-20) | VIEW_REPORTS |
| /api/admin/customers, /employees, /pricing-rules, /settings, /announcements, /audit-logs | Customers, staff, pricing, policy, announcements, audit | Admin / VIEW_CUSTOMERS |

## 7. Database Design

### 7.1 Overview

The production database is PostgreSQL. The schema is created and versioned by Flyway migrations (V1 initial schema, V2 reference data, V3 vendor-specific protection). The same portable schema runs on H2 in PostgreSQL compatibility mode for the automated tests. All monetary values use NUMERIC(10,2); all time values are stored as local facility time.

### 7.2 Tables

**Database tables**

| Table | Purpose | Key columns | Integrity constraints |
|---|---|---|---|
| users | All accounts (customers, employees, administrators) | id, email, password_hash, full_name, phone, role, enabled, failed_login_attempts, locked_until | PK id; UNIQUE email; CHECK role |
| customer_profiles | Optional customer details | user_id, city, date_of_birth, preferred_position | PK/FK user_id (cascade) |
| user_permissions | Staff permissions | user_id, permission | PK (user_id, permission); FK users |
| pitches | Pitches offered by the facility | id, name, description, location, pitch_size, surface, capacity, hourly_price, open_time, close_time, active | UNIQUE name; CHECK price >= 0, close > open, capacity > 0 |
| pitch_facilities | Facilities of a pitch | pitch_id, facility | PK (pitch_id, facility); FK pitches |
| pitch_images | Image gallery | id, pitch_id, url, caption, sort_order | FK pitches (cascade) |
| bookings | Reservations | id, reference, customer_id, pitch_id, start_time, end_time, duration_minutes, total_price, status, version | UNIQUE reference; FK users, pitches; CHECK end > start, price >= 0, status; EXCLUDE overlap (PostgreSQL) |
| payments | One payment record per booking | id, booking_id, amount, method, status, paid_at, confirmed_by, note | UNIQUE booking_id; CHECK method, status, amount >= 0 |
| pricing_rules | Weekend, peak-hour and promotion rules | id, name, rule_type, pitch_id, days_of_week, start_time, end_time, valid_from, valid_to, percent_change, active | CHECK type; CHECK percent between -90 and 200 |
| working_hours | Facility opening hours per weekday | day_of_week, is_open, open_time, close_time | UNIQUE day_of_week; CHECK close > open |
| blocked_times | Maintenance, blocked periods, holidays | id, pitch_id (null = whole facility), block_type, start_time, end_time, reason | CHECK type; CHECK end > start |
| notifications | In-app notifications | id, user_id, type, title, message, is_read, booking_reference | FK users (cascade); index (user_id, is_read) |
| audit_logs | Audit trail of staff actions | actor_id, actor_email, action, entity_type, entity_id, details | index created_at |
| system_settings | Booking policy (key/value) | setting_key, setting_value, description | PK setting_key |

### 7.3 Entity-relationship diagram

The diagram shows the tables with their main columns (PK = primary key, FK = foreign key) and the cardinalities of the relationships. working_hours, audit_logs and system_settings have no foreign keys; blocked_times.created_by also references users and is left out of the drawing for readability.

```mermaid
erDiagram
    users ||--o| customer_profiles : "has profile"
    users ||--o{ user_permissions : "is granted"
    users ||--o{ bookings : "books (customer_id)"
    users ||--o{ notifications : "receives"
    users |o--o{ payments : "confirms (confirmed_by)"
    bookings ||--|| payments : "is paid by"
    pitches ||--o{ bookings : "is reserved by"
    pitches ||--o{ pitch_images : "shows"
    pitches ||--o{ pitch_facilities : "offers"
    pitches |o--o{ pricing_rules : "is priced by"
    pitches |o--o{ blocked_times : "is blocked by"
    customer_profiles {
        string user_id PK, FK
        string city
        string date_of_birth
        string preferred_position
    }
    users {
        string id PK
        string email
        string password_hash
        string full_name
        string role
        string enabled
        string locked_until
    }
    user_permissions {
        string user_id PK, FK
        string permission PK
    }
    notifications {
        string id PK
        string user_id FK
        string type
        string title
        string is_read
        string booking_reference
    }
    bookings {
        string id PK
        string reference
        string customer_id FK
        string pitch_id FK
        string start_time
        string end_time
        string total_price
        string status
    }
    payments {
        string id PK
        string booking_id FK
        string amount
        string method
        string status
        string confirmed_by FK
    }
    pitch_images {
        string id PK
        string pitch_id FK
        string url
        string caption
        string sort_order
    }
    pitches {
        string id PK
        string name
        string pitch_size
        string surface
        string capacity
        string hourly_price
        string active
    }
    pitch_facilities {
        string pitch_id PK, FK
        string facility PK
    }
    pricing_rules {
        string id PK
        string pitch_id FK
        string rule_type
        string days_of_week
        string percent_change
    }
    blocked_times {
        string id PK
        string pitch_id FK
        string block_type
        string start_time
        string end_time
        string created_by FK
    }
```

_Figure 2: Entity-relationship diagram of the PostgreSQL database_

### 7.4 Relationships

- A user has at most one customer profile and any number of permissions (1:0..1 and 1:N).
- A customer has many bookings; a pitch has many bookings, images, facilities, pricing rules and blocked times (1:N).
- Every booking has exactly one payment record (1:1, enforced by a unique foreign key); a payment may reference the staff member who confirmed it.
- A pricing rule or blocked time without a pitch applies to every pitch.

### 7.5 Integrity and concurrency control

- **Pessimistic locking:** booking creation and rescheduling read the pitch with SELECT ... FOR UPDATE, so concurrent requests for the same pitch are serialised before the overlap check.
- **Overlap query:** active bookings (PENDING, CONFIRMED, COMPLETED) and blocked periods overlapping [start, end) are searched inside the same transaction.
- **Exclusion constraint (PostgreSQL):** ex_bookings_no_overlap uses btree_gist and tsrange(start_time, end_time, '[)') so the database itself refuses overlapping active bookings on the same pitch.
- **Optimistic version column** on bookings detects lost updates during status changes.
- Check constraints mirror the domain enumerations, and unique constraints protect email, pitch name, booking reference and payment-per-booking.

### 7.6 Status values

**Enumerated status values**

| Entity | Values | Meaning |
|---|---|---|
| Booking status | PENDING, CONFIRMED, COMPLETED, CANCELLED, REJECTED | PENDING, CONFIRMED and COMPLETED occupy the slot; CANCELLED and REJECTED release it |
| Payment status | UNPAID, PENDING_VERIFICATION, PAID, REFUNDED | Only staff can set PAID or REFUNDED |
| Payment method | CASH_AT_FACILITY, MANUAL_TRANSFER | No online payment method exists |
| Block type | MAINTENANCE, BLOCKED, HOLIDAY | HOLIDAY closes the whole facility |
| Role | CUSTOMER, EMPLOYEE, ADMIN | EMPLOYEE rights depend on explicit permissions |

## 8. Implementation Details

### 8.1 Booking engine

A reservation request (pitch, date, start time, duration, optional notes) is processed by BookingService.create inside one database transaction:

- The pitch row is read with SELECT ... FOR UPDATE (PitchRepository.findByIdForUpdate). Concurrent requests for the same pitch wait here, so the following checks always see the bookings committed by the request before them.
- AvailabilityService.validateRules checks the pitch is active, the duration is between the configured minimum and maximum and a multiple of the 30-minute slot, the start is aligned to a slot, at least the minimum lead time in the future and within the booking horizon, the facility is open that day and the whole booking lies inside the opening hours.
- AvailabilityService.checkConflicts searches occupying bookings (PENDING, CONFIRMED, COMPLETED) with existing.start < new.end and existing.end > new.start, and blocked periods of the pitch or of the whole facility. Intervals are half-open [start, end), so a booking ending at 18:00 does not clash with one starting at 18:00.
- PricingService.calculate prices the booking per 30-minute segment from the hourly price and the percentage of every active pricing rule that applies to that segment (weekend, peak hour, promotion, pitch-specific or global).
- The booking is stored with a unique reference (FP-yymmdd-XXXXX), status PENDING (or CONFIRMED when automatic confirmation is enabled), and an UNPAID cash payment record for the same amount; the customer receives an in-app notification and the action is audited.
- On PostgreSQL the exclusion constraint ex_bookings_no_overlap rejects any overlapping active booking that might bypass the service, as a last line of defence.

**Overlap decisions of the booking engine (existing confirmed booking 18:00-19:30)**

| Case | Requested slot | Decision |
|---|---|---|
| Same start and end | 18:00-19:30 | Refused, 409 SLOT_UNAVAILABLE |
| Same start, shorter / longer | 18:00-19:00, 18:00-20:00 | Refused, 409 SLOT_UNAVAILABLE |
| Inside the existing booking | 18:30-19:00 | Refused, 409 SLOT_UNAVAILABLE |
| Partial overlap at start / end | 17:30-18:30, 19:00-20:00 | Refused, 409 SLOT_UNAVAILABLE |
| Encloses the existing booking | 17:30-20:00 | Refused, 409 SLOT_UNAVAILABLE |
| Adjacent before / after | 16:30-18:00, 19:30-21:00 | Accepted, 201 Created |
| Closed day / outside opening hours | any slot | Refused, 422 FACILITY_CLOSED / OUTSIDE_OPERATING_HOURS |
| Maintenance or blocked period | overlapping the block | Refused, 409 SLOT_BLOCKED |
| Concurrent overlapping requests | 6 different overlapping windows at once | Exactly one accepted, the others 409 |

_Each row is an executed assertion of BookingEngineEdgeCaseTest (see the Actual Test Results chapter); cancelling a booking returns its slots to AVAILABLE in the availability grid._

### 8.2 Booking status lifecycle

**Allowed booking status transitions (BookingStatus.canTransitionTo)**

| From | Allowed targets | Who | Notes |
|---|---|---|---|
| PENDING | CONFIRMED, REJECTED, CANCELLED | Staff (confirm, reject, cancel); customer (cancel) | A rejection or staff cancellation requires a reason. |
| CONFIRMED | CANCELLED, COMPLETED | Staff; customer may cancel before the cancellation deadline | Completion is only possible after the start time. |
| COMPLETED, CANCELLED, REJECTED | none (final) | - | Any other change returns 409 INVALID_STATUS_TRANSITION. |

PENDING, CONFIRMED and COMPLETED bookings occupy their slot; CANCELLED and REJECTED bookings release it immediately. Rescheduling by staff repeats the same validation and conflict check while ignoring the booking being moved, and recalculates the price; the payment amount follows the new price unless the payment is already PAID or REFUNDED.

### 8.3 Payments

No online payment gateway is integrated, and the system does not pretend otherwise. Each booking has exactly one payment record with method CASH_AT_FACILITY (default) or MANUAL_TRANSFER:

**Payment statuses**

| Status | Set by | Meaning |
|---|---|---|
| UNPAID | System, when the booking is created | Nothing received yet; pay in cash at the facility. |
| PENDING_VERIFICATION | Customer ("I have transferred the money") | A manual transfer was reported and waits for staff verification. |
| PAID | Staff with CONFIRM_PAYMENTS | Cash received or transfer verified; counts as revenue. Not allowed for cancelled or rejected bookings. |
| REFUNDED | Staff with CONFIRM_PAYMENTS | Money returned for a cancelled or rejected booking; no longer counted as revenue. |

### 8.4 Administration dashboard and reports

All dashboard figures are database queries executed on every request; none are stored or hard-coded. The dashboard shows paid revenue (sum of PAID payment amounts), the total number of reservations and the number per status (pending, confirmed, completed, cancelled, rejected), today's and upcoming reservations, payments awaiting verification, registered customers, active and deactivated pitches, today's schedule and the most recent bookings. An automated test compares every dashboard figure with the corresponding rows in the database. Reports accept a date range and an optional pitch, show bookings, revenue, utilisation, peak hours and customer activity, and can be exported as CSV.

### 8.5 Frontend

The frontend consists of static HTML pages with vanilla JavaScript modules that call the REST API with fetch. All dynamic text is HTML-escaped before it is inserted into the page. The customer portal has a home page, pitch list with filters, pitch details with a live availability grid, a booking page, registration, login and an account page (bookings, profile, notifications). The administration portal is a single page with sections that are shown or hidden according to the user's role and permissions; the server checks the same permissions again on every request, so hiding a menu entry is never the only protection.

## 9. Screenshots of the Working Application

The screenshots below were taken from the application running locally on http://localhost:8080 against the PostgreSQL database with its demonstration data. They were not edited. Personal data shown belongs to generated demonstration accounts.

![Figure 3: Customer portal: home page with live facility figures](screenshots/fpms-01-home.png)

_Figure 3: Customer portal: home page with live facility figures_

_Pitch count, starting price and opening hours are loaded from the API._

![Figure 4: Customer portal: pitch list filtered to 5-a-side pitches](screenshots/fpms-02-pitches.png)

_Figure 4: Customer portal: pitch list filtered to 5-a-side pitches_

_Filters are applied by the API; the result count reflects the response._

![Figure 5: Customer portal: pitch details with pricing rules and the availability grid](screenshots/fpms-03-pitch-details.png)

_Figure 5: Customer portal: pitch details with pricing rules and the availability grid_

_Booked and past slots are disabled; the per-hour price of each slot includes the active pricing rules._

![Figure 6: Customer portal: registration form](screenshots/fpms-04-register.png)

_Figure 6: Customer portal: registration form_

_Validation messages come from the server._

![Figure 7: Customer portal: login form](screenshots/fpms-05-login.png)

_Figure 7: Customer portal: login form_

![Figure 8: Customer portal: reservation confirmation dialog with the server price quote](screenshots/fpms-06-booking-confirm.png)

_Figure 8: Customer portal: reservation confirmation dialog with the server price quote_

_43.13 JOD = 90 minutes at 25.00 JOD/h with the +15% peak-hour rule (37.50 x 1.15, rounded half-up)._

![Figure 9: Customer portal: booking confirmation page with reference, price and payment status](screenshots/fpms-06-booking.png)

_Figure 9: Customer portal: booking confirmation page with reference, price and payment status_

_New bookings start as Pending with an Unpaid cash-at-facility payment. This booking was cancelled after the screenshot._

![Figure 10: Customer portal: account overview of a signed-in customer](screenshots/fpms-07-account.png)

_Figure 10: Customer portal: account overview of a signed-in customer_

_Upcoming games, totals and unread notifications come from the customer's own records._

![Figure 11: Customer portal: booking history (upcoming tab)](screenshots/fpms-07b-account-bookings.png)

_Figure 11: Customer portal: booking history (upcoming tab)_

_Each booking shows its status and payment status (Unpaid, Pending verification, Paid)._

![Figure 12: Administration portal: dashboard](screenshots/fpms-08-admin-dashboard.png)

_Figure 12: Administration portal: dashboard_

_Every figure is calculated from the database on request._

![Figure 13: Administration portal: booking management](screenshots/fpms-09-admin-bookings.png)

_Figure 13: Administration portal: booking management_

_Confirm, reject, cancel, complete and reschedule actions follow the status lifecycle._

![Figure 14: Administration portal: schedule (calendar)](screenshots/fpms-10-admin-schedule.png)

_Figure 14: Administration portal: schedule (calendar)_

![Figure 15: Administration portal: working hours, holidays and maintenance](screenshots/fpms-11-admin-hours.png)

_Figure 15: Administration portal: working hours, holidays and maintenance_

![Figure 16: Administration portal: payments](screenshots/fpms-12-admin-payments.png)

_Figure 16: Administration portal: payments_

_Cash and manual transfer payments only._

![Figure 17: Administration portal: pitch management](screenshots/fpms-13-admin-pitches.png)

_Figure 17: Administration portal: pitch management_

![Figure 18: Administration portal: customers](screenshots/fpms-14-admin-customers.png)

_Figure 18: Administration portal: customers_

![Figure 19: Administration portal: employees, roles and permissions](screenshots/fpms-15-admin-employees.png)

_Figure 19: Administration portal: employees, roles and permissions_

![Figure 20: Administration portal: pricing rules](screenshots/fpms-16-admin-pricing.png)

_Figure 20: Administration portal: pricing rules_

![Figure 21: Administration portal: reports with date range and CSV export](screenshots/fpms-17-admin-reports.png)

_Figure 21: Administration portal: reports with date range and CSV export_

![Figure 22: Administration portal: booking policy, announcements and audit log](screenshots/fpms-18-admin-settings.png)

_Figure 22: Administration portal: booking policy, announcements and audit log_

![Figure 23: Customer portal at a mobile width (390 px)](screenshots/fpms-19-mobile-home.png)

_Figure 23: Customer portal at a mobile width (390 px)_

_Responsive layout without horizontal scrolling._

## 10. Testing Methodology

### 10.1 Test strategy

Testing combines behaviour-driven acceptance tests, black-box API tests and white-box unit tests, all written with JUnit 5 and executed by Maven Surefire in a single build (mvn clean verify). JaCoCo measures the code covered by all of them together and fails the build when line coverage drops below 80% or branch coverage below 75%.

**Test levels and techniques**

| Level | Technique | Tools | Location | Test cases |
|---|---|---|---|---|
| Acceptance (BDD) | Gherkin scenarios per requirement | Cucumber 7, Spring, MockMvc | src/test/resources/features, com.fpms.bdd | 118 |
| System / API (black-box) | Equivalence partitioning, 2-value BVA | JUnit 5, Spring Boot Test, MockMvc, H2 | com.fpms.blackbox | 316 |
| Unit (white-box) | Statement and branch coverage | JUnit 5, Mockito | com.fpms.service (Fr*WhiteBoxTest) | 436 |
| End-to-end | Complete customer and administrator journeys over real HTTP | JUnit 5, Spring Boot Test (random port), java.net.http | com.fpms.e2e | 2 |
| Supporting | Booking engine edge cases, integration and unit tests outside the FR tables | JUnit 5, Mockito, Spring Boot Test | com.fpms.integration, com.fpms.service | 28 |

### 10.2 End-to-end tests

UserJourneyEndToEndTest starts the complete application on a random port and drives it with a real HTTP client, exactly as the browser pages do. The **customer journey** loads the public pages, registers, logs in, browses and filters pitches, opens a pitch, checks availability for a date, requests a quote, books (the stored price must equal the quote and the slot must become BOOKED), finds the booking in the history and the notifications, cancels it (the slot must become AVAILABLE again) and logs out (the old token must be refused). The **administrator journey** logs in, reads the dashboard, creates and edits a pitch, reviews pending bookings, confirms one and rejects another, records a cash payment, adds a maintenance block and checks the schedule and that the blocked slot cannot be booked, compares report revenue with the payment, exports CSV and checks that a receptionist, a customer and an anonymous caller get exactly the access their role allows. These tests use HTTP, not a scripted browser; the HTML/JavaScript pages themselves were checked manually in a browser.

### 10.3 Behaviour-driven development

Each requirement has a feature file written in Gherkin (Given / When / Then / And) using business language. The scenarios are executable: a shared library of step definitions drives the real REST API through Spring MockMvc against a freshly seeded database, so every scenario in this report was actually run by Cucumber and its result is taken from the Cucumber JSON report.

### 10.4 Black-box testing: equivalence partitioning and 2-BVA

Black-box cases treat the running application as a closed box and call the public REST API exactly like the frontend does. For every input, valid and invalid equivalence classes were identified and one representative value per class was tested (EP). For every bounded input the two-value boundary value analysis tests each boundary and its nearest invalid neighbour: minimum - 1 step and minimum, maximum and maximum + 1 step (2-BVA). The Actual Output column contains the HTTP status and the response summary captured from the real response.

### 10.5 White-box testing: statement and branch coverage

White-box cases are unit tests that call service methods directly, with repositories replaced by Mockito mocks and a fixed clock. Statement coverage cases (SC) make sure every statement of the method under test executes at least once; branch coverage cases (BC) exercise both outcomes of every decision (true and false of each if, loop and ternary condition). The Input Condition column names the method and the statement or branch targeted. The Actual Output is the value returned or the business error thrown, rendered in a canonical form (for example "returns 28.75" or "throws 409 SLOT_UNAVAILABLE").

### 10.6 JUnit 5 test infrastructure

- **Spring Boot Test + MockMvc:** API tests run the complete application (security filters, controllers, services, JPA) in-process.
- **H2 in PostgreSQL mode** with the same Flyway migrations as production; the database is truncated and re-seeded before every test so tests are independent.
- **Fixed clock:** a java.time.Clock bean is fixed to 2026-11-09 08:00, so date-dependent rules (lead time, horizon, deadlines) are deterministic.
- **Mockito:** white-box tests isolate one service from the database and from collaborators.
- **Evidence recorder:** every EP, 2-BVA, statement and branch test writes its ID, input, expected output, actual output and verdict to target/test-evidence/evidence.jsonl; this report is generated from that file.
- **Concurrency tests:** several threads released by a latch submit the same reservation (FR-10) or different overlapping windows (BookingEngineEdgeCaseTest) at the same moment; exactly one may succeed and exactly one row may be stored.

### 10.7 Coverage measurement

The JaCoCo Maven plugin instruments the classes during the test phase, writes the HTML report to target/site/jacoco/index.html and enforces the thresholds in the verify phase (LINE covered ratio >= 0.80, BRANCH covered ratio >= 0.75; the application main class is excluded).

### 10.8 Test environment of the reported run

| Field | Value |
|---|---|
| **Executed** | 2026-11-06 18:57 |
| **Java runtime** | Eclipse Adoptium 21.0.12.1 |
| **Operating system** | Windows 11 10.0 |
| **Build command** | mvnw clean verify |
| **Results source** | target (fresh test run) |
| **Report generated** | 2026-11-06 19:15 |

## 11. Requirement #1 — User Registration (FR-01)

### 11.1 Requirement #1 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-01 |
| **Requirement title** | User Registration |
| **Actor(s)** | Visitor |
| **Detailed description** | A visitor creates a customer account by entering a full name, an email address, a phone number, a password and the password confirmation. The system validates every field, stores the password as a BCrypt hash, creates an empty customer profile, sends a welcome notification and signs the new customer in by returning a JWT access token. |
| **Preconditions** | • The visitor is not signed in.<br>• The email address is not registered to another account. |
| **Business rules** | • Full name: 2-100 characters; letters, spaces, apostrophes, dots and hyphens only.<br>• Email: valid format, at most 120 characters, unique (case-insensitive).<br>• Phone: 7-15 digits, optional leading +, spaces and dashes allowed.<br>• Password: 8-64 characters containing at least one letter and one digit; confirmation must match.<br>• New accounts always receive the CUSTOMER role. |
| **Implementation** | AuthController.register, AuthService.register, ValidationRules.validateRegistration |
| **Automated tests** | Fr01RegistrationBlackBoxTest, Fr01RegistrationWhiteBoxTest, CucumberSuite (FR-01-registration.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a visitor I want to create a customer account So that I can reserve football pitches online_

```gherkin
@FR-01
Feature: FR-01 User registration
  As a visitor
  I want to create a customer account
  So that I can reserve football pitches online

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor registers with valid details
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    Then the response status should be 201
    And the response field "user.role" should be "CUSTOMER"
    And the response field "user.email" should be "sami@example.com"
    And the response field "token" should not be empty

  Scenario: Registration is refused when the email is already registered
    When I register with the following details:
      | fullName | Ahmad Two         |
      | email    | ahmad@example.com |
      | phone    | 0791234567        |
      | password | Passw0rd          |
    Then the response status should be 409
    And the error code should be "EMAIL_IN_USE"

  Scenario: Registration is refused for a malformed email address
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami.example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "email"

  Scenario: Registration is refused when the password has no digit
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Password         |
    Then the response status should be 400
    And the field errors should include "password"

  Scenario: Registration is refused when the confirmation does not match
    When I register with the following details:
      | fullName        | Sami Odeh        |
      | email           | sami@example.com |
      | phone           | 0791234567       |
      | password        | Passw0rd         |
      | confirmPassword | Passw0rd!        |
    Then the response status should be 400
    And the field errors should include "confirmPassword"

  Scenario: The new customer can log in immediately after registering
    When I register with the following details:
      | fullName | Sami Odeh        |
      | email    | sami@example.com |
      | phone    | 0791234567       |
      | password | Passw0rd         |
    And I log in with email "sami@example.com" and password "Passw0rd"
    Then the response status should be 200
    And the response field "user.fullName" should be "Sami Odeh"
```

**Executed scenarios of FR-01-registration.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Visitor registers with valid details | Scenario | 1 | Passed |
| 2 | Registration is refused when the email is already registered | Scenario | 1 | Passed |
| 3 | Registration is refused for a malformed email address | Scenario | 1 | Passed |
| 4 | Registration is refused when the password has no digit | Scenario | 1 | Passed |
| 5 | Registration is refused when the confirmation does not match | Scenario | 1 | Passed |
| 6 | The new customer can log in immediately after registering | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 11.2 Table 1-1: Equivalence Partition Test Cases (FR-01)

**Table 1-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-01-01 | Valid class: every field valid, email not registered | name=Sami Odeh, email=sami@example.com, phone=0791234567, password=Passw0rd | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created, token issued, role CUSTOMER | Pass |
| EP-01-02 | Invalid class: email already registered | email=ahmad@example.com (existing account) | HTTP 409 - EMAIL_IN_USE: An account with this email already exists | HTTP 409 - EMAIL_IN_USE | Pass |
| EP-01-03 | Invalid class: malformed email address | email=sami.example.com | HTTP 400 - VALIDATION_FAILED: Email address format is invalid | HTTP 400 - VALIDATION_FAILED (email format) | Pass |
| EP-01-04 | Invalid class: password has no digit | password=Password | HTTP 400 - VALIDATION_FAILED: Password must contain at least one letter and one digit | HTTP 400 - VALIDATION_FAILED (letter and digit required) | Pass |
| EP-01-05 | Invalid class: confirmation differs from password | password=Passw0rd, confirmPassword=Passw0rd! | HTTP 400 - VALIDATION_FAILED: Password confirmation does not match | HTTP 400 - VALIDATION_FAILED (confirmation) | Pass |
| EP-01-06 | Invalid class: name contains digits | name=Sami 99 | HTTP 400 - VALIDATION_FAILED: Full name may only contain letters, spaces, apostrophes, dots and hyphens | HTTP 400 - VALIDATION_FAILED (name characters) | Pass |
| EP-01-07 | Invalid class: phone contains letters | phone=07ABC12345 | HTTP 400 - VALIDATION_FAILED: Phone number may only contain digits and an optional leading + | HTTP 400 - VALIDATION_FAILED (phone characters) | Pass |
| EP-01-08 | Invalid class: all required fields empty | name='', email='', phone='', password='' | HTTP 400 - VALIDATION_FAILED: Full name is required [fields: fullName, password, email, phone] | HTTP 400 - VALIDATION_FAILED (all fields) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationBlackBoxTest._

### 11.3 Table 1-2: 2-BVA Test Cases (FR-01)

**Table 1-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-01-01 | Name length = 1 (min - 1) | name=S | HTTP 400 - VALIDATION_FAILED: Full name must be between 2 and 100 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-02 | Name length = 2 (min) | name=Sa | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-03 | Name length = 100 (max) | name='A'+99x'a' (100 chars) | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-04 | Name length = 101 (max + 1) | name='A'+100x'a' (101 chars) | HTTP 400 - VALIDATION_FAILED: Full name must be between 2 and 100 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-05 | Password length = 7 (min - 1) | password=Pass123 | HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-06 | Password length = 8 (min) | password=Pass1234 | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-07 | Password length = 64 (max) | password='P1'+62x'a' (64 chars) | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-08 | Password length = 65 (max + 1) | password='P1'+63x'a' (65 chars) | HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-09 | Phone digits = 6 (min - 1) | phone=123456 | HTTP 400 - VALIDATION_FAILED: Phone number must contain between 7 and 15 digits | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-01-10 | Phone digits = 7 (min) | phone=1234567 | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-11 | Phone digits = 15 (max) | phone=+962791234567890 | HTTP 201 - token issued, role=CUSTOMER | HTTP 201 - account created | Pass |
| BVA-01-12 | Phone digits = 16 (max + 1) | phone=+9627912345678901 | HTTP 400 - VALIDATION_FAILED: Phone number must contain between 7 and 15 digits | HTTP 400 - VALIDATION_FAILED | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationBlackBoxTest._

### 11.4 Table 1-3: Statement Coverage Test Cases (FR-01)

**Table 1-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-01-01 | validateRegistration: every validator reaches its final 'return null' | Ahmad Nasser / new.player@example.com / +962 79-111-0009 / Secret123 x2 | returns no errors | returns no errors | Pass |
| SC-01-02 | validateRegistration: putIfError stores an error for every field and the confirmation check | name '', email 'x', phone 'abc', password 'short', confirm 'other' | returns errors [confirmPassword, email, fullName, password, phone] | returns errors [confirmPassword, email, fullName, password, phone] | Pass |
| SC-01-03 | register: null request statement throws MALFORMED_REQUEST | req = null | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| SC-01-04 | register: field errors statement throws VALIDATION_FAILED | fullName 'A', other fields valid | throws 400 VALIDATION_FAILED [fullName] | throws 400 VALIDATION_FAILED [fullName] | Pass |
| SC-01-05 | register: duplicate e-mail statement throws EMAIL_IN_USE | valid form, e-mail already registered | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |
| SC-01-06 | register: all success statements (save user + profile, notify, audit, issue token) | valid form, new e-mail | returns CUSTOMER +962791110009 token=true | returns CUSTOMER +962791110009 token=true | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationWhiteBoxTest._

### 11.5 Table 1-4: Branch Coverage Test Cases (FR-01)

**Table 1-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-01-01 | validateName: name == null -> TRUE | null | returns Full name is required | returns Full name is required | Pass |
| BC-01-02 | validateName: name.isBlank() -> TRUE | '   ' | returns Full name is required | returns Full name is required | Pass |
| BC-01-03 | validateName: length < 2 -> TRUE | 'A' | returns Full name must be between 2 and 100 characters | returns Full name must be between 2 and 100 characters | Pass |
| BC-01-04 | validateName: length > 100 -> TRUE | 'a' x 101 | returns Full name must be between 2 and 100 characters | returns Full name must be between 2 and 100 characters | Pass |
| BC-01-05 | validateName: pattern match -> FALSE | 'J0hn' | returns Full name may only contain letters, spaces, apostrophes, dots and hyphens | returns Full name may only contain letters, spaces, apostrophes, dots and hyphens | Pass |
| BC-01-06 | validateEmail: null/blank -> TRUE | '' | returns Email is required | returns Email is required | Pass |
| BC-01-07 | validateEmail: length > 120 -> TRUE | 111 x 'a' + '@example.com' (123 chars) | returns Email must not exceed 120 characters | returns Email must not exceed 120 characters | Pass |
| BC-01-08 | validateEmail: pattern match -> FALSE | 'player@site' | returns Email address format is invalid | returns Email address format is invalid | Pass |
| BC-01-09 | validatePhone: null/blank -> TRUE | null | returns Phone number is required | returns Phone number is required | Pass |
| BC-01-10 | validatePhone: digits pattern -> FALSE | '07911A0009' | returns Phone number may only contain digits and an optional leading + | returns Phone number may only contain digits and an optional leading + | Pass |
| BC-01-11 | validatePhone: startsWith('+') -> TRUE and digit count within range | '+1234567' | returns null | returns null | Pass |
| BC-01-12 | validatePhone: startsWith('+') -> FALSE, digits < 7 -> TRUE | '123456' | returns Phone number must contain between 7 and 15 digits | returns Phone number must contain between 7 and 15 digits | Pass |
| BC-01-13 | validatePhone: digits > 15 -> TRUE | '1234567890123456' | returns Phone number must contain between 7 and 15 digits | returns Phone number must contain between 7 and 15 digits | Pass |
| BC-01-14 | validatePassword: null/empty -> TRUE | '' | returns Password is required | returns Password is required | Pass |
| BC-01-15 | validatePassword: length > 64 -> TRUE | 'a1' x 33 (66 chars) | returns Password must be between 8 and 64 characters | returns Password must be between 8 and 64 characters | Pass |
| BC-01-16 | validatePassword: hasDigit -> FALSE | 'Password' | returns Password must contain at least one letter and one digit | returns Password must contain at least one letter and one digit | Pass |
| BC-01-17 | validatePassword: hasLetter -> FALSE | '12345678' | returns Password must contain at least one letter and one digit | returns Password must contain at least one letter and one digit | Pass |
| BC-01-18 | validatePassword: character neither letter nor digit (both if-branches FALSE) | 'Abc-1234' | returns null | returns null | Pass |
| BC-01-19 | validateRegistration: password != null && !equals(confirm) -> TRUE | valid fields, confirm 'Secret124' | returns errors [confirmPassword] | returns errors [confirmPassword] | Pass |
| BC-01-20 | validateRegistration: password == null -> confirmation check skipped | valid fields, password null, confirm null | returns errors [password] | returns errors [password] | Pass |
| BC-01-21 | normalizePhone / normalizeEmail: value == null -> TRUE | null, null | returns null\|null | returns null\|null | Pass |
| BC-01-22 | normalizePhone / normalizeEmail: value == null -> FALSE | ' 079-111 0009 ', ' Player@Example.COM ' | returns 0791110009\|player@example.com | returns 0791110009\|player@example.com | Pass |
| BC-01-23 | register: errors.isEmpty() -> TRUE and existsByEmail -> FALSE | valid form, new e-mail | returns new.player@example.com | returns new.player@example.com | Pass |
| BC-01-24 | register: existsByEmail -> TRUE (no user saved) | valid form, existing e-mail | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |

_Result: 24 of 24 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr01RegistrationWhiteBoxTest._

## 12. Requirement #2 — Login and Logout (FR-02)

### 12.1 Requirement #2 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-02 |
| **Requirement title** | Login and Logout |
| **Actor(s)** | Customer, Employee, Administrator |
| **Detailed description** | A registered user signs in with email and password and receives a signed JWT (HMAC-SHA256, configurable lifetime of 480 minutes by default) containing the user id, role and a unique token id. Wrong credentials produce one generic message so that the existence of an account is not revealed. After five consecutive failures the account is locked for 15 minutes. Logging out revokes the token id so that the same token can no longer be used. |
| **Preconditions** | • The user account exists and is enabled (for successful login).<br>• For logout, the user holds a valid token. |
| **Business rules** | • Email comparison is case-insensitive.<br>• Blank email or password is rejected with CREDENTIALS_REQUIRED.<br>• 5 failed attempts lock the account for 15 minutes (HTTP 423 ACCOUNT_LOCKED).<br>• Deactivated accounts cannot sign in (HTTP 403).<br>• Revoked, expired, tampered or disabled-user tokens are rejected with HTTP 401. |
| **Implementation** | AuthController.login/logout/me, AuthService.login/logout, JwtService, JwtAuthenticationFilter, TokenRevocationService |
| **Automated tests** | Fr02LoginLogoutBlackBoxTest, Fr02LoginLogoutWhiteBoxTest, CucumberSuite (FR-02-login-logout.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a registered user I want to sign in securely and sign out again So that only I can use my account_

```gherkin
@FR-02
Feature: FR-02 Login and logout
  As a registered user
  I want to sign in securely and sign out again
  So that only I can use my account

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Customer logs in with correct credentials
    When I log in with email "ahmad@example.com" and password "Customer@123"
    Then the response status should be 200
    And the response field "user.role" should be "CUSTOMER"
    And the response field "token" should not be empty

  Scenario: Login with a wrong password is rejected with a generic message
    When I log in with email "ahmad@example.com" and password "Wrong123"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Login with blank credentials is rejected
    When I log in with email "" and password ""
    Then the response status should be 400
    And the error code should be "CREDENTIALS_REQUIRED"

  Scenario: The account is locked after five failed attempts
    When I log in with email "ahmad@example.com" and a wrong password 5 times
    And I log in with email "ahmad@example.com" and password "Customer@123"
    Then the response status should be 423
    And the error code should be "ACCOUNT_LOCKED"

  Scenario: A token can no longer be used after logout
    Given I am logged in as "customer Ahmad"
    When I log out
    Then the response status should be 204
    When I send a GET request to "/api/auth/me"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"
```

**Executed scenarios of FR-02-login-logout.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Customer logs in with correct credentials | Scenario | 1 | Passed |
| 2 | Login with a wrong password is rejected with a generic message | Scenario | 1 | Passed |
| 3 | Login with blank credentials is rejected | Scenario | 1 | Passed |
| 4 | The account is locked after five failed attempts | Scenario | 1 | Passed |
| 5 | A token can no longer be used after logout | Scenario | 1 | Passed |

_5 of 5 scenario definitions passed (5 executions including outline examples)._

### 12.2 Table 2-1: Equivalence Partition Test Cases (FR-02)

**Table 2-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-02-01 | Valid class: registered customer, correct password | email=ahmad@example.com, password=Customer@123 | HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - token issued, role CUSTOMER | Pass |
| EP-02-02 | Valid class: administrator, correct password | email=admin@fpms.local, password=Admin@123 | HTTP 200 - token issued, role=ADMIN | HTTP 200 - token issued, role ADMIN | Pass |
| EP-02-03 | Invalid class: correct email, wrong password | email=ahmad@example.com, password=Wrong123 | HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED (generic message) | Pass |
| EP-02-04 | Invalid class: email not registered | email=nobody@example.com, password=Passw0rd | HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED (same generic message) | Pass |
| EP-02-05 | Invalid class: blank email and password | email='', password='' | HTTP 400 - CREDENTIALS_REQUIRED: Email and password are required | HTTP 400 - CREDENTIALS_REQUIRED | Pass |
| EP-02-06 | Invalid class: account deactivated by admin | email=lina@example.com (deactivated), password=Player@123 | HTTP 403 - FORBIDDEN: This account has been deactivated. Please contact the facility. | HTTP 403 - FORBIDDEN (account deactivated) | Pass |
| EP-02-07 | Valid class: logout with a valid token, then reuse the token | POST /api/auth/logout, then GET /api/auth/me with the same token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 204 on logout; old token rejected with HTTP 401 | Pass |
| EP-02-08 | Valid class: email typed in upper case | email=AHMAD@EXAMPLE.COM, password=Customer@123 | HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - token issued | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutBlackBoxTest._

### 12.3 Table 2-2: 2-BVA Test Cases (FR-02)

**Table 2-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-02-01 | Failed attempts = 4 (lock threshold - 1) | 4 wrong passwords, then correct password | HTTP 200 - token issued, role=CUSTOMER | HTTP 200 - login succeeds (not locked) | Pass |
| BVA-02-02 | Failed attempts = 5 (lock threshold) | 5 wrong passwords, then correct password | HTTP 423 - ACCOUNT_LOCKED: Too many failed attempts. The account is locked until 08:15. | HTTP 423 - ACCOUNT_LOCKED for 15 minutes | Pass |
| BVA-02-03 | Password length = 1 (shortest non-empty) | email=ahmad@example.com, password=C | HTTP 401 - UNAUTHORIZED: Invalid email or password | HTTP 401 - UNAUTHORIZED | Pass |
| BVA-02-04 | Password length = 0 (empty) | email=ahmad@example.com, password='' | HTTP 400 - CREDENTIALS_REQUIRED: Email and password are required | HTTP 400 - CREDENTIALS_REQUIRED | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutBlackBoxTest._

### 12.4 Table 2-3: Statement Coverage Test Cases (FR-02)

**Table 2-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-02-01 | login: missing credentials statement | req = null | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| SC-02-02 | login: unknown account statement | nobody@example.com / Secret123 | throws 401 UNAUTHORIZED | throws 401 UNAUTHORIZED | Pass |
| SC-02-03 | login: locked account statement | lockedUntil = now + 10 min | throws 423 ACCOUNT_LOCKED | throws 423 ACCOUNT_LOCKED | Pass |
| SC-02-04 | login: wrong password statements incl. lockout block | 5th wrong password | returns 401 UNAUTHORIZED, lockedUntil=2026-11-09T08:15, attempts=0 | returns 401 UNAUTHORIZED, lockedUntil=2026-11-09T08:15, attempts=0 | Pass |
| SC-02-05 | login: deactivated account statement | correct password, enabled = false | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-02-06 | login: success statements (reset counters, audit, issue token) | user4@example.com / Secret123 | returns CUSTOMER attempts=0 token=true | returns CUSTOMER attempts=0 token=true | Pass |
| SC-02-07 | logout: revoke statement | jti 'abc', expires in 1 h | returns revoked=true | returns revoked=true | Pass |
| SC-02-08 | JwtAuthenticationFilter: authenticate() statements | Bearer <valid token for user 4> | returns chain continued, authenticated [ROLE_CUSTOMER] | returns chain continued, authenticated [ROLE_CUSTOMER] | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutWhiteBoxTest._

### 12.5 Table 2-4: Branch Coverage Test Cases (FR-02)

**Table 2-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-02-01 | login guard: email == null -> TRUE | null / Secret123 | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-02 | login guard: email.isBlank() -> TRUE | '  ' / Secret123 | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-03 | login guard: password == null -> TRUE | user4@example.com / null | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-04 | login guard: password.isEmpty() -> TRUE | user4@example.com / '' | throws 400 CREDENTIALS_REQUIRED | throws 400 CREDENTIALS_REQUIRED | Pass |
| BC-02-05 | login: isLocked(now) -> FALSE (lock already expired) | lockedUntil = now - 1 min | returns lockedUntil=null | returns lockedUntil=null | Pass |
| BC-02-06 | login: attempts >= max -> FALSE (4th failure) | 4th wrong password | returns 401 UNAUTHORIZED, lockedUntil=null, attempts=4 | returns 401 UNAUTHORIZED, lockedUntil=null, attempts=4 | Pass |
| BC-02-07 | constructor: props.security() == null -> defaults (5 attempts, 15 min) | no security properties, 5th wrong password | returns lockedUntil=2026-11-09T08:15 | returns lockedUntil=2026-11-09T08:15 | Pass |
| BC-02-08 | TokenRevocationService: tokenId == null -> TRUE (ignored) | revoke(null), isRevoked(null) | returns false | returns false | Pass |
| BC-02-09 | TokenRevocationService: entry expiry before now -> removed | jti 'old' expired 1 s ago | returns false | returns false | Pass |
| BC-02-10 | JwtService: secret < 32 bytes -> ephemeral key; expirationMinutes <= 0 -> 480 min | secret 'short', expiration 0 | returns 28800 s, token parses=true | returns 28800 s, token parses=true | Pass |
| BC-02-11 | JwtService: props.jwt() == null -> ephemeral key and 480 min | jwt properties absent | returns 28800 | returns 28800 | Pass |
| BC-02-12 | JwtService.parse: JwtException caught -> empty | 'not-a-jwt' | returns empty | returns empty | Pass |
| BC-02-13 | JwtService.parse: valid signature -> claims | token for user 4 | returns 4 CUSTOMER | returns 4 CUSTOMER | Pass |
| BC-02-14 | filter: header == null -> TRUE | no Authorization header | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-15 | filter: startsWith('Bearer ') -> FALSE | 'Basic dXNlcjpwYXNz' | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-16 | filter: isRevoked(jti) -> TRUE (logged-out token) | Bearer <revoked token> | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-17 | filter: subject not numeric -> NumberFormatException caught | token with subject 'null' | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-18 | filter: user enabled -> FALSE | valid token, account deactivated after login | returns chain continued, anonymous | returns chain continued, anonymous | Pass |
| BC-02-19 | filter: user locked -> TRUE | valid token, account locked | returns chain continued, anonymous | returns chain continued, anonymous | Pass |

_Result: 19 of 19 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr02LoginLogoutWhiteBoxTest._

## 13. Requirement #3 — Manage Customer Profile (FR-03)

### 13.1 Requirement #3 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-03 |
| **Requirement title** | Manage Customer Profile |
| **Actor(s)** | Customer |
| **Detailed description** | A signed-in customer views the profile (account details plus total bookings, upcoming bookings and unread notifications), updates name, phone, city, date of birth and preferred position, and changes the password after confirming the current one. |
| **Preconditions** | • The customer is signed in with a valid token. |
| **Business rules** | • City at most 60 characters; preferred position at most 30 characters; blank optional values are stored as empty.<br>• Date of birth must give an age between 10 and 100 years and cannot be in the future.<br>• Password change requires the correct current password; the new password follows the registration rules and must differ from the current one. |
| **Implementation** | CustomerController.profile/updateProfile/changePassword, ProfileService, ValidationRules.validateProfile |
| **Automated tests** | Fr03ProfileBlackBoxTest, Fr03ProfileWhiteBoxTest, CucumberSuite (FR-03-profile.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to view and update my personal details and password So that the facility can contact me and my account stays secure_

```gherkin
@FR-03
Feature: FR-03 Manage customer profile
  As a customer
  I want to view and update my personal details and password
  So that the facility can contact me and my account stays secure

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer views the profile with booking statistics
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/profile"
    Then the response status should be 200
    And the response field "user.email" should be "ahmad@example.com"
    And the response field "totalBookings" should be "0"

  Scenario: Profile cannot be viewed without logging in
    Given I am a guest visitor
    When I send a GET request to "/api/profile"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Customer updates the profile with valid details
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile" with:
      """
      {"fullName": "Ahmad Nasser", "phone": "0791110001", "city": "Irbid",
       "dateOfBirth": "1995-05-10", "preferredPosition": "Goalkeeper"}
      """
    Then the response status should be 200
    And the response field "city" should be "Irbid"
    And the response field "preferredPosition" should be "Goalkeeper"

  Scenario: A date of birth in the future is rejected
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile" with:
      """
      {"fullName": "Ahmad Nasser", "phone": "0791110001", "city": "Amman", "dateOfBirth": "2027-01-01"}
      """
    Then the response status should be 400
    And the field errors should include "dateOfBirth"

  Scenario: Customer changes the password and logs in with the new one
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile/password" with:
      """
      {"currentPassword": "Customer@123", "newPassword": "NewPass123", "confirmPassword": "NewPass123"}
      """
    Then the response status should be 200
    When I log in with email "ahmad@example.com" and password "NewPass123"
    Then the response status should be 200

  Scenario: Password change is refused when the current password is wrong
    Given I am logged in as "customer Ahmad"
    When I send a PUT request to "/api/profile/password" with:
      """
      {"currentPassword": "Wrong123", "newPassword": "NewPass123", "confirmPassword": "NewPass123"}
      """
    Then the response status should be 400
    And the field errors should include "currentPassword"
```

**Executed scenarios of FR-03-profile.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Customer views the profile with booking statistics | Scenario | 1 | Passed |
| 2 | Profile cannot be viewed without logging in | Scenario | 1 | Passed |
| 3 | Customer updates the profile with valid details | Scenario | 1 | Passed |
| 4 | A date of birth in the future is rejected | Scenario | 1 | Passed |
| 5 | Customer changes the password and logs in with the new one | Scenario | 1 | Passed |
| 6 | Password change is refused when the current password is wrong | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 13.2 Table 3-1: Equivalence Partition Test Cases (FR-03)

**Table 3-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-03-01 | Valid class: authenticated customer views profile | GET /api/profile with customer token | HTTP 200 | HTTP 200 - profile with account and statistics | Pass |
| EP-03-02 | Invalid class: no authentication token | GET /api/profile without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-03-03 | Valid class: all profile fields valid | phone=0791110001, city=Irbid, dateOfBirth=1995-05-10, position=Goalkeeper | HTTP 200 | HTTP 200 - profile updated | Pass |
| EP-03-04 | Invalid class: phone not numeric | phone=abc | HTTP 400 - VALIDATION_FAILED: Phone number may only contain digits and an optional leading + | HTTP 400 - VALIDATION_FAILED (phone) | Pass |
| EP-03-05 | Valid class: correct current password, valid new password | current=Customer@123, new=NewPass123, confirm=NewPass123 | HTTP 200 - message=Password changed successfully | HTTP 200 - password changed; login with new password succeeds | Pass |
| EP-03-06 | Invalid class: current password incorrect | current=Wrong123, new=NewPass123 | HTTP 400 - VALIDATION_FAILED: Current password is incorrect | HTTP 400 - VALIDATION_FAILED (currentPassword) | Pass |
| EP-03-07 | Invalid class: new password equals current password | current=Customer@123, new=Customer@123 | HTTP 400 - VALIDATION_FAILED: New password must be different from the current password | HTTP 400 - VALIDATION_FAILED (newPassword) | Pass |
| EP-03-08 | Invalid class: date of birth in the future | dateOfBirth=2027-01-01 | HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years | HTTP 400 - VALIDATION_FAILED (dateOfBirth) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileBlackBoxTest._

### 13.3 Table 3-2: 2-BVA Test Cases (FR-03)

**Table 3-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-03-01 | Age = 9 years 364 days (min - 1 day), today 2026-11-09 | dateOfBirth=2016-11-10 | HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-02 | Age = exactly 10 years (min) | dateOfBirth=2016-11-09 | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-03 | Age = 100 years (max) | dateOfBirth=1926-11-08 | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-04 | Age = 101 years (max + 1) | dateOfBirth=1925-11-09 | HTTP 400 - VALIDATION_FAILED: Age must be between 10 and 100 years | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-05 | City length = 60 (max) | city=60 x 'a' | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-06 | City length = 61 (max + 1) | city=61 x 'a' | HTTP 400 - VALIDATION_FAILED: City must not exceed 60 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-07 | Preferred position length = 30 (max) | position=30 x 'b' | HTTP 200 | HTTP 200 - profile updated | Pass |
| BVA-03-08 | Preferred position length = 31 (max + 1) | position=31 x 'b' | HTTP 400 - VALIDATION_FAILED: Preferred position must not exceed 30 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-09 | New password length = 7 (min - 1) | new=Abcdef1 | HTTP 400 - VALIDATION_FAILED: Password must be between 8 and 64 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-03-10 | New password length = 8 (min) | new=Abcdef12 | HTTP 200 - message=Password changed successfully | HTTP 200 - password changed | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileBlackBoxTest._

### 13.4 Table 3-3: Statement Coverage Test Cases (FR-03)

**Table 3-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-03-01 | validateProfile: req == null statement | req = null | returns errors [request] | returns errors [request] | Pass |
| SC-03-02 | validateProfile: every error statement executed | name '', phone 'x', city 61 chars, position 31 chars, dob tomorrow | returns errors [city, dateOfBirth, fullName, phone, preferredPosition] | returns errors [city, dateOfBirth, fullName, phone, preferredPosition] | Pass |
| SC-03-03 | update: success statements (user + profile saved, audit, reload) | name 'Ahmad Nasser', phone '0791110001', city ' Amman ', dob 2000-01-01, position 'Midfielder' | returns Ahmad Nasser 0791110001 Amman 2000-01-01 Midfielder | returns Ahmad Nasser 0791110001 Amman 2000-01-01 Midfielder | Pass |
| SC-03-04 | update: validation-failure statement | fullName 'A' | throws 400 VALIDATION_FAILED [fullName] | throws 400 VALIDATION_FAILED [fullName] | Pass |
| SC-03-05 | get: statistics statements (total, upcoming, unread) | 3 bookings (1 upcoming confirmed), 2 unread | returns total=3 upcoming=1 unread=2 | returns total=3 upcoming=1 unread=2 | Pass |
| SC-03-06 | changePassword: success statements (new hash stored) | Secret123 -> NewSecret456 (confirmed) | returns new password active=true | returns new password active=true | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileWhiteBoxTest._

### 13.5 Table 3-4: Branch Coverage Test Cases (FR-03)

**Table 3-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-03-01 | validateProfile: city/position/dob == null -> all optional checks skipped | city null, dob null, position null | returns no errors | returns no errors | Pass |
| BC-03-02 | validateProfile: city length > 60 -> FALSE | city 60 chars | returns no errors | returns no errors | Pass |
| BC-03-03 | validateProfile: city length > 60 -> TRUE | city 61 chars | returns errors [city] | returns errors [city] | Pass |
| BC-03-04 | validateProfile: position length > 30 -> TRUE | position 31 chars | returns errors [preferredPosition] | returns errors [preferredPosition] | Pass |
| BC-03-05 | validateProfile: dob.isAfter(today) -> TRUE | dob 2026-11-10 | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-06 | validateProfile: age < 10 -> TRUE | dob 2016-11-10 (age 9) | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-07 | validateProfile: age > 100 -> TRUE | dob 1925-11-09 (age 101) | returns errors [dateOfBirth] | returns errors [dateOfBirth] | Pass |
| BC-03-08 | validateProfile: dob present and all age conditions FALSE | dob 2016-11-09 (age 10) | returns no errors | returns no errors | Pass |
| BC-03-09 | update: profile not found -> orElseGet creates it; blank city -> null | no stored profile, city '  ' | returns profile saved city=null | returns profile saved city=null | Pass |
| BC-03-10 | changePassword: req == null -> TRUE | req = null | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-11 | changePassword: currentPassword.isEmpty() -> TRUE | current '' | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-12 | changePassword: encoder.matches -> FALSE | current 'Wrong1234' | throws 400 VALIDATION_FAILED [currentPassword] | throws 400 VALIDATION_FAILED [currentPassword] | Pass |
| BC-03-13 | changePassword: validatePassword(new) != null -> TRUE | new 'short1' | throws 400 VALIDATION_FAILED [newPassword] | throws 400 VALIDATION_FAILED [newPassword] | Pass |
| BC-03-14 | changePassword: new.equals(current) -> TRUE | new 'Secret123' | throws 400 VALIDATION_FAILED [newPassword] | throws 400 VALIDATION_FAILED [newPassword] | Pass |
| BC-03-15 | changePassword: new.equals(confirm) -> FALSE | new 'NewSecret456', confirm 'NewSecret457' | throws 400 VALIDATION_FAILED [confirmPassword] | throws 400 VALIDATION_FAILED [confirmPassword] | Pass |
| BC-03-16 | get: profile == null -> city/dob/position null | user without profile row | returns city=null dob=null position=null | returns city=null dob=null position=null | Pass |
| BC-03-17 | findUser: user not found -> NOT_FOUND | userId 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |

_Result: 17 of 17 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr03ProfileWhiteBoxTest._

## 14. Requirement #4 — Browse Available Pitches (FR-04)

### 14.1 Requirement #4 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-04 |
| **Requirement title** | Browse Available Pitches |
| **Actor(s)** | Visitor, Customer |
| **Detailed description** | Anyone can list the active pitches of the facility with name, size, surface, capacity, hourly price, opening hours, facilities, cover image and a short description. When a date is supplied the list shows how many free slots each pitch has that day and, optionally, only pitches that still have free slots. |
| **Preconditions** | • At least one pitch exists. No sign-in is required. |
| **Business rules** | • Inactive pitches are never listed publicly.<br>• Dates before today or more than 30 days ahead have no bookable slots.<br>• Pitches are sorted by name. |
| **Implementation** | PublicController.browse, PitchService.browse, DtoMapper.pitchSummary |
| **Automated tests** | Fr04BrowsePitchesBlackBoxTest, Fr04BrowseWhiteBoxTest, CucumberSuite (FR-04-browse-pitches.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a visitor or customer I want to see the list of pitches offered by the facility So that I can choose where to play_

```gherkin
@FR-04
Feature: FR-04 Browse available pitches
  As a visitor or customer
  I want to see the list of pitches offered by the facility
  So that I can choose where to play

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor sees every active pitch
    When I send a GET request to "/api/pitches"
    Then the response status should be 200
    And the response should contain 5 items
    And an item should have "name" equal to "Falcon Arena"
    And every item should have "active" equal to "true"

  Scenario: Inactive pitches are hidden from customers
    When I send a GET request to "/api/pitches"
    Then no item should have "name" equal to "Training Ground B"

  Scenario: A pitch deactivated by the administrator disappears from the list
    Given I am logged in as "the administrator"
    And I send a PATCH request to "/api/admin/pitches/{pitch:Olive Grove Pitch}/status" with:
      """
      {"enabled": false}
      """
    When I send a GET request to "/api/pitches"
    Then the response should contain 4 items
    And no item should have "name" equal to "Olive Grove Pitch"

  Scenario: Only pitches with free slots are listed for a chosen date
    When I send a GET request to "/api/pitches?date=2026-11-09&onlyAvailable=true"
    Then the response status should be 200
    And the response should contain 5 items

  Scenario: No pitch is offered for a date in the past
    When I send a GET request to "/api/pitches?date=2026-11-08&onlyAvailable=true"
    Then the response status should be 200
    And the response should contain 0 items
```

**Executed scenarios of FR-04-browse-pitches.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Visitor sees every active pitch | Scenario | 1 | Passed |
| 2 | Inactive pitches are hidden from customers | Scenario | 1 | Passed |
| 3 | A pitch deactivated by the administrator disappears from the list | Scenario | 1 | Passed |
| 4 | Only pitches with free slots are listed for a chosen date | Scenario | 1 | Passed |
| 5 | No pitch is offered for a date in the past | Scenario | 1 | Passed |

_5 of 5 scenario definitions passed (5 executions including outline examples)._

### 14.2 Table 4-1: Equivalence Partition Test Cases (FR-04)

**Table 4-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-04-01 | Valid class: anonymous visitor, no filters | GET /api/pitches | HTTP 200 - 5 item(s) | HTTP 200 - 5 active pitches | Pass |
| EP-04-02 | Valid class: inactive pitch exists (Training Ground B) | GET /api/pitches | HTTP 200 - 5 item(s) | HTTP 200 - Training Ground B not listed | Pass |
| EP-04-03 | Valid class: browse for a specific open date | date=2026-11-10 | HTTP 200 - 5 item(s) | HTTP 200 - each pitch shows its number of free slots | Pass |
| EP-04-04 | Invalid class: malformed date | date=2026-13-01 | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-04-05 | Valid class: a pitch is deactivated by the admin | Deactivate Olive Grove Pitch, then GET /api/pitches | HTTP 200 - 4 item(s) | HTTP 200 - 4 pitches | Pass |
| EP-04-06 | Valid class: facility closed on the chosen day, only available pitches requested | Tuesday closed; date=2026-11-10, onlyAvailable=true | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitches | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowsePitchesBlackBoxTest._

### 14.3 Table 4-2: 2-BVA Test Cases (FR-04)

**Table 4-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-04-01 | Date = today (first bookable day) | date=2026-11-09, onlyAvailable=true | HTTP 200 - 5 item(s) | HTTP 200 - 5 pitches with free slots | Pass |
| BVA-04-02 | Date = yesterday (today - 1) | date=2026-11-08, onlyAvailable=true | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitches (all slots in the past) | Pass |
| BVA-04-03 | Date = today + 30 days (max advance) | date=2026-12-09, onlyAvailable=true | HTTP 200 - 5 item(s) | HTTP 200 - 5 pitches | Pass |
| BVA-04-04 | Date = today + 31 days (max advance + 1) | date=2026-12-10, onlyAvailable=true | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitches (beyond booking horizon) | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowsePitchesBlackBoxTest._

### 14.4 Table 4-3: Statement Coverage Test Cases (FR-04)

**Table 4-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-04-01 | browse: default filter statements, every active pitch summarised | filter = null | returns Falcon Arena(null), Royal Stadium(null) | returns Falcon Arena(null), Royal Stadium(null) | Pass |
| SC-04-02 | browse: date given -> availability + slot count statements | date = 2026-11-10 | returns Falcon Arena(30), Royal Stadium(30) | returns Falcon Arena(30), Royal Stadium(30) | Pass |
| SC-04-03 | browse: onlyAvailable && !available -> 'continue' statement | date = 2026-11-10 (facility closed), onlyAvailable = true | returns 0 item(s) | returns 0 item(s) | Pass |
| SC-04-04 | pitchSummary: cover image, truncated description and facilities statements | 1 image, description 150 chars, facilities {PARKING} | returns /images/a.svg 140 [PARKING] | returns /images/a.svg 140 [PARKING] | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowseWhiteBoxTest._

### 14.5 Table 4-4: Branch Coverage Test Cases (FR-04)

**Table 4-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-04-01 | browse: filter == null -> TRUE (default filter) | filter = null | returns 2 item(s) | returns 2 item(s) | Pass |
| BC-04-02 | browse: matchesFilter -> FALSE ('continue') | q = 'royal' | returns Royal Stadium(null) | returns Royal Stadium(null) | Pass |
| BC-04-03 | browse: date == null -> slots null, available = TRUE | date = null, onlyAvailable = true | returns 2 item(s) | returns 2 item(s) | Pass |
| BC-04-04 | browse: date set, startTime == null, slots > 0 -> available, onlyAvailable keeps pitch | date = 2026-11-10, onlyAvailable = true | returns Falcon Arena(30), Royal Stadium(30) | returns Falcon Arena(30), Royal Stadium(30) | Pass |
| BC-04-05 | browse: available FALSE but onlyAvailable FALSE -> pitch still listed | date = 2026-11-10 (closed), onlyAvailable = false | returns Falcon Arena(0), Royal Stadium(0) | returns Falcon Arena(0), Royal Stadium(0) | Pass |
| BC-04-06 | pitchSummary: images empty -> placeholder; description <= 140; facilities empty | no images, short description, no facilities | returns /images/pitch-placeholder.svg\|Test pitch number 1 with floodlights\|[] | returns /images/pitch-placeholder.svg\|Test pitch number 1 with floodlights\|[] | Pass |
| BC-04-07 | pitchSummary: description length > 140 -> FALSE at the boundary | description 140 chars | returns 140 truncated=false | returns 140 truncated=false | Pass |

_Result: 7 of 7 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr04BrowseWhiteBoxTest._

## 15. Requirement #5 — Search and Filter Pitches (FR-05)

### 15.1 Requirement #5 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-05 |
| **Requirement title** | Search and Filter Pitches |
| **Actor(s)** | Visitor, Customer |
| **Detailed description** | The pitch list can be narrowed by free text (name, location or description), pitch size, surface type, minimum and maximum hourly price, and by a requested date, start time and duration so that only pitches free at that time are returned. |
| **Preconditions** | • No sign-in is required. |
| **Business rules** | • Prices must be non-negative and minimum price cannot exceed maximum price.<br>• A start time or duration requires a date; duration must be 1-480 minutes.<br>• Unknown enumeration values (size, surface) are rejected with MALFORMED_REQUEST.<br>• Filters are combined with logical AND. |
| **Implementation** | PitchService.browse/validateFilter/matchesFilter/isRequestedSlotFree |
| **Automated tests** | Fr05SearchFilterBlackBoxTest, Fr05SearchFilterWhiteBoxTest, CucumberSuite (FR-05-search-filter.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to search pitches by name, size, surface, price and free time So that I quickly find a pitch that suits my game_

```gherkin
@FR-05
Feature: FR-05 Search and filter pitches
  As a customer
  I want to search pitches by name, size, surface, price and free time
  So that I quickly find a pitch that suits my game

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Search by part of the pitch name
    When I send a GET request to "/api/pitches?q=falcon"
    Then the response status should be 200
    And the response should contain 1 item
    And the response field "0.name" should be "Falcon Arena"

  Scenario: Filter by pitch size
    When I send a GET request to "/api/pitches?size=FIVE_A_SIDE"
    Then the response should contain 2 items
    And every item should have "size" equal to "FIVE_A_SIDE"

  Scenario: Combine size, surface and maximum price filters
    When I send a GET request to "/api/pitches?size=SEVEN_A_SIDE&surface=ARTIFICIAL_TURF&maxPrice=40"
    Then the response should contain 1 item
    And the response field "0.name" should be "Olive Grove Pitch"

  Scenario: Only pitches free at the requested time are returned
    When I send a GET request to "/api/pitches?date=2026-11-12&startTime=10:00&duration=60&onlyAvailable=true"
    Then the response should contain 4 items
    And no item should have "name" equal to "Eagle Park"

  Scenario: A minimum price above the maximum price is rejected
    When I send a GET request to "/api/pitches?minPrice=50&maxPrice=20"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "minPrice"

  Scenario: An unknown size value is rejected
    When I send a GET request to "/api/pitches?size=HUGE"
    Then the response status should be 400
    And the error code should be "MALFORMED_REQUEST"
```

**Executed scenarios of FR-05-search-filter.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Search by part of the pitch name | Scenario | 1 | Passed |
| 2 | Filter by pitch size | Scenario | 1 | Passed |
| 3 | Combine size, surface and maximum price filters | Scenario | 1 | Passed |
| 4 | Only pitches free at the requested time are returned | Scenario | 1 | Passed |
| 5 | A minimum price above the maximum price is rejected | Scenario | 1 | Passed |
| 6 | An unknown size value is rejected | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 15.2 Table 5-1: Equivalence Partition Test Cases (FR-05)

**Table 5-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-05-01 | Valid class: text matches a pitch name | q=falcon | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| EP-05-02 | Valid class: text matches nothing | q=zzz | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitch(es) | Pass |
| EP-05-03 | Valid class: filter by size 5-a-side | size=FIVE_A_SIDE | HTTP 200 - 2 item(s) | HTTP 200 - 2 pitch(es) | Pass |
| EP-05-04 | Valid class: filter by surface natural grass | surface=NATURAL_GRASS | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| EP-05-05 | Invalid class: minimum price greater than maximum price | minPrice=50&maxPrice=20 | HTTP 400 - VALIDATION_FAILED: Minimum price cannot exceed maximum price | HTTP 400 - VALIDATION_FAILED (minPrice) | Pass |
| EP-05-06 | Invalid class: negative minimum price | minPrice=-1 | HTTP 400 - VALIDATION_FAILED: Minimum price cannot be negative | HTTP 400 - VALIDATION_FAILED (minPrice) | Pass |
| EP-05-07 | Invalid class: start time given without a date | startTime=18:00 | HTTP 400 - VALIDATION_FAILED: Choose a date when filtering by time | HTTP 400 - VALIDATION_FAILED (date) | Pass |
| EP-05-08 | Invalid class: unknown size value | size=HUGE | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-05-09 | Valid class: only pitches free at a date/time (Eagle Park under maintenance) | date=2026-11-12&startTime=10:00&duration=60&onlyAvailable=true | HTTP 200 - 4 item(s) | HTTP 200 - 4 pitch(es) | Pass |
| EP-05-10 | Valid class: combined size + surface + price filters | size=SEVEN_A_SIDE&surface=ARTIFICIAL_TURF&maxPrice=40 | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterBlackBoxTest._

### 15.3 Table 5-2: 2-BVA Test Cases (FR-05)

**Table 5-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-05-01 | Max price = 24.99 (cheapest pitch price - 0.01) | maxPrice=24.99 | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitch(es) | Pass |
| BVA-05-02 | Max price = 25.00 (equal to cheapest pitch price) | maxPrice=25.00 | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| BVA-05-03 | Min price = 120.00 (equal to most expensive pitch) | minPrice=120.00 | HTTP 200 - 1 item(s) | HTTP 200 - 1 pitch(es) | Pass |
| BVA-05-04 | Min price = 120.01 (most expensive + 0.01) | minPrice=120.01 | HTTP 200 - 0 item(s) | HTTP 200 - 0 pitch(es) | Pass |
| BVA-05-05 | Duration = 0 (min - 1) | date=2026-11-10&startTime=10:00&duration=0 | HTTP 400 - VALIDATION_FAILED: Duration must be between 1 and 480 minutes | HTTP 400 - VALIDATION_FAILED (duration) | Pass |
| BVA-05-06 | Duration = 1 (min) | date=2026-11-10&startTime=10:00&duration=1 | HTTP 200 - 5 item(s) | HTTP 200 - list returned | Pass |
| BVA-05-07 | Duration = 480 (max) | date=2026-11-10&startTime=10:00&duration=480 | HTTP 200 - 5 item(s) | HTTP 200 - list returned | Pass |
| BVA-05-08 | Duration = 481 (max + 1) | date=2026-11-10&startTime=10:00&duration=481 | HTTP 400 - VALIDATION_FAILED: Duration must be between 1 and 480 minutes | HTTP 400 - VALIDATION_FAILED (duration) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterBlackBoxTest._

### 15.4 Table 5-3: Statement Coverage Test Cases (FR-05)

**Table 5-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-05-01 | validateFilter: no throw statement reached (all checks pass) | min 20, max 50, date 2026-11-10 14:00, 60 min | returns valid | returns valid | Pass |
| SC-05-02 | validateFilter: negative minimum price statement | minPrice -1 | throws 400 VALIDATION_FAILED [minPrice] | throws 400 VALIDATION_FAILED [minPrice] | Pass |
| SC-05-03 | validateFilter: negative maximum price statement | maxPrice -1 | throws 400 VALIDATION_FAILED [maxPrice] | throws 400 VALIDATION_FAILED [maxPrice] | Pass |
| SC-05-04 | validateFilter: min > max statement | min 50, max 20 | throws 400 VALIDATION_FAILED [minPrice] | throws 400 VALIDATION_FAILED [minPrice] | Pass |
| SC-05-05 | validateFilter: start time without date statement | startTime 14:00, date null | throws 400 VALIDATION_FAILED [date] | throws 400 VALIDATION_FAILED [date] | Pass |
| SC-05-06 | validateFilter: invalid duration statement | duration 0 | throws 400 VALIDATION_FAILED [duration] | throws 400 VALIDATION_FAILED [duration] | Pass |
| SC-05-07 | matchesFilter: every criterion evaluated and satisfied | q 'falcon', 5-a-side, artificial turf, 20-30 | returns true | returns true | Pass |
| SC-05-08 | browse -> isRequestedSlotFree: validateBooking succeeds, 'return true' | 2026-11-10 14:00, 60 min, slot free | returns true | returns true | Pass |
| SC-05-09 | browse -> isRequestedSlotFree: ApiException caught, 'return false' | 2026-11-10 14:00, 60 min, slot booked | returns false | returns false | Pass |

_Result: 9 of 9 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterWhiteBoxTest._

### 15.5 Table 5-4: Branch Coverage Test Cases (FR-05)

**Table 5-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-05-01 | matchesFilter: q blank -> text check skipped | q '  ' | returns true | returns true | Pass |
| BC-05-02 | matchesFilter: name FALSE, location TRUE | q 'north' | returns true | returns true | Pass |
| BC-05-03 | matchesFilter: name FALSE, location FALSE, description TRUE | q 'rebound' | returns true | returns true | Pass |
| BC-05-04 | matchesFilter: !text -> TRUE (return false) | q 'stadium' | returns false | returns false | Pass |
| BC-05-05 | matchesFilter: size != filter size -> TRUE | size ELEVEN_A_SIDE | returns false | returns false | Pass |
| BC-05-06 | matchesFilter: surface != filter surface -> TRUE | surface NATURAL_GRASS | returns false | returns false | Pass |
| BC-05-07 | matchesFilter: price < minPrice -> TRUE | min 25.01 (price 25.00) | returns false | returns false | Pass |
| BC-05-08 | matchesFilter: price <= maxPrice -> FALSE | max 24.99 (price 25.00) | returns false | returns false | Pass |
| BC-05-09 | matchesFilter: price == min and price == max -> both checks pass | min 25.00, max 25.00 | returns true | returns true | Pass |
| BC-05-10 | validateFilter: min > max -> FALSE when equal | min 25, max 25 | returns valid | returns valid | Pass |
| BC-05-11 | validateFilter: duration > 480 -> TRUE | duration 481 | throws 400 VALIDATION_FAILED [duration] | throws 400 VALIDATION_FAILED [duration] | Pass |
| BC-05-12 | validateFilter: duration <= 0 FALSE and > 480 FALSE | duration 480 | returns valid | returns valid | Pass |
| BC-05-13 | browse: duration == null -> policy minimum (60 min) used for the slot check | 2026-11-10 14:30, no duration, booking at 15:00 | returns false | returns false | Pass |
| BC-05-14 | browse: requestAvailable != null -> used instead of slot count (rule violation) | 2026-11-10 22:30, 60 min (past closing) | returns false | returns false | Pass |

_Result: 14 of 14 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr05SearchFilterWhiteBoxTest._

## 16. Requirement #6 — View Pitch Details (FR-06)

### 16.1 Requirement #6 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-06 |
| **Requirement title** | View Pitch Details |
| **Actor(s)** | Visitor, Customer, Administrator |
| **Detailed description** | The pitch details page shows the full description, location, size, surface, capacity, hourly price, facilities, the image gallery, the weekly opening schedule (pitch hours intersected with facility working hours) and the pricing rules that can apply to the pitch. |
| **Preconditions** | • The pitch exists. Inactive pitches are visible to staff only. |
| **Business rules** | • Unknown or inactive pitch ids return HTTP 404 to the public.<br>• Staff with the admin endpoint can open inactive pitches. |
| **Implementation** | PublicController.details, AdminController.pitch, PitchService.details, PricingService.rulesForPitch |
| **Automated tests** | Fr06PitchDetailsBlackBoxTest, Fr06PitchDetailsWhiteBoxTest, CucumberSuite (FR-06-pitch-details.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to see the full description, photos, facilities, price and opening hours of a pitch So that I know exactly what I am booking_

```gherkin
@FR-06
Feature: FR-06 View pitch details
  As a customer
  I want to see the full description, photos, facilities, price and opening hours of a pitch
  So that I know exactly what I am booking

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Visitor opens the details of an active pitch
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}"
    Then the response status should be 200
    And the response field "name" should be "Falcon Arena"
    And the response field "hourlyPrice" should be "25.00"
    And the response field "location" should be "North Wing, Golden Goal Sports Park"
    And the response field "images" should contain 2 items
    And the response field "weeklySchedule" should contain 7 items

  Scenario: Requesting a pitch that does not exist
    When I send a GET request to "/api/pitches/999"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: An inactive pitch is not shown to the public
    When I send a GET request to "/api/pitches/{pitch:Training Ground B}"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: The administrator can still open an inactive pitch
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/pitches/{pitch:Training Ground B}"
    Then the response status should be 200
    And the response field "active" should be "false"
```

**Executed scenarios of FR-06-pitch-details.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Visitor opens the details of an active pitch | Scenario | 1 | Passed |
| 2 | Requesting a pitch that does not exist | Scenario | 1 | Passed |
| 3 | An inactive pitch is not shown to the public | Scenario | 1 | Passed |
| 4 | The administrator can still open an inactive pitch | Scenario | 1 | Passed |

_4 of 4 scenario definitions passed (4 executions including outline examples)._

### 16.2 Table 6-1: Equivalence Partition Test Cases (FR-06)

**Table 6-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-06-01 | Valid class: existing active pitch | GET /api/pitches/{Falcon Arena} | HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=25.0 | HTTP 200 - name, 2 images, 4 facilities, 7-day schedule, 3 pricing rules, 24h cancellation policy | Pass |
| EP-06-02 | Invalid class: pitch id does not exist | GET /api/pitches/999 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| EP-06-03 | Invalid class: inactive pitch requested publicly | GET /api/pitches/{Training Ground B} | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| EP-06-04 | Valid class: inactive pitch requested by administrator | GET /api/admin/pitches/{Training Ground B} as admin | HTTP 200 - name=Training Ground B, active=false, hourlyPrice=35.0 | HTTP 200 - details with active=false | Pass |
| EP-06-05 | Invalid class: non-numeric id | GET /api/pitches/abc | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-06-06 | Valid class: weekly schedule combines pitch and facility hours | GET /api/pitches/{Eagle Park} (pitch 09-22, facility Friday 10-23) | HTTP 200 - name=Eagle Park, active=true, hourlyPrice=45.0 | HTTP 200 - Friday shown as 10:00-22:00 | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsBlackBoxTest._

### 16.3 Table 6-2: 2-BVA Test Cases (FR-06)

**Table 6-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-06-01 | Pitch id = 1 (lowest existing id) | GET /api/pitches/1 | HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=25.0 | HTTP 200 - Falcon Arena | Pass |
| BVA-06-02 | Pitch id = 0 (lowest id - 1) | GET /api/pitches/0 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| BVA-06-03 | Pitch id = 6 (highest existing id, inactive pitch) via admin | GET /api/admin/pitches/6 | HTTP 200 - name=Training Ground B, active=false, hourlyPrice=35.0 | HTTP 200 - Training Ground B | Pass |
| BVA-06-04 | Pitch id = 7 (highest id + 1) via admin | GET /api/admin/pitches/7 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsBlackBoxTest._

### 16.4 Table 6-3: Statement Coverage Test Cases (FR-06)

**Table 6-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-06-01 | details: all statements for an active pitch (schedule, rules, policy) | pitch id 3 | returns Eagle Park 45.00 days=4 rules=1 cancelHours=24 | returns Eagle Park 45.00 days=4 rules=1 cancelHours=24 | Pass |
| SC-06-02 | details: orElseThrow NOT_FOUND statement | pitch id 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-06-03 | details: inactive pitch statement throws NOT_FOUND | inactive pitch, includeInactive false | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-06-04 | details: schedule mapping statements, sorted Monday first | 4 working-hours rows | returns MON 10:00-21:00, TUE 09:00-22:00, WED closed, THU closed | returns MON 10:00-21:00, TUE 09:00-22:00, WED closed, THU closed | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsWhiteBoxTest._

### 16.5 Table 6-4: Branch Coverage Test Cases (FR-06)

**Table 6-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-06-01 | details: !active && !includeInactive -> FALSE (admin view) | inactive pitch, includeInactive true | returns active=false | returns active=false | Pass |
| BC-06-02 | schedule: pitch open after facility open -> pitch time; pitch close before facility close -> pitch time | Tuesday facility 08:00-23:00, pitch 09:00-22:00 | returns TUE 09:00-22:00 | returns TUE 09:00-22:00 | Pass |
| BC-06-03 | schedule: facility open later / closes earlier -> facility times | Monday facility 10:00-21:00, pitch 09:00-22:00 | returns MON 10:00-21:00 | returns MON 10:00-21:00 | Pass |
| BC-06-04 | schedule: w.isOpen() -> FALSE | Wednesday closed | returns WED closed | returns WED closed | Pass |
| BC-06-05 | schedule: close.isAfter(open) -> FALSE (windows do not overlap) | Thursday facility 22:00-23:30, pitch closes 22:00 | returns THU closed | returns THU closed | Pass |
| BC-06-06 | rulesForPitch: pitch null TRUE / same pitch TRUE / other pitch FALSE; validTo null / today kept, yesterday dropped | 5 active rules | returns Weekend (All pitches), Eagle promo (Eagle Park), Last day (All pitches) | returns Weekend (All pitches), Eagle promo (Eagle Park), Last day (All pitches) | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr06PitchDetailsWhiteBoxTest._

## 17. Requirement #7 — View Available Time Slots (FR-07)

### 17.1 Requirement #7 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-07 |
| **Requirement title** | View Available Time Slots |
| **Actor(s)** | Visitor, Customer |
| **Detailed description** | For a chosen pitch and date the system returns every 30-minute slot between the effective opening and closing time with its status (AVAILABLE, BOOKED, BLOCKED or PAST), the hourly rate of the slot after pricing rules and, for blocked slots, the reason. |
| **Preconditions** | • The pitch exists and is active. |
| **Business rules** | • Effective hours = pitch hours intersected with the facility working hours of that weekday.<br>• Slots starting before now + 30 minutes lead time, or more than 30 days ahead, are PAST.<br>• Slots overlapping PENDING, CONFIRMED or COMPLETED bookings are BOOKED; slots overlapping maintenance, blocked periods or holidays are BLOCKED.<br>• On a closed day open=false and no slots are returned. |
| **Implementation** | PublicController.availability, PitchService.availability, AvailabilityService |
| **Automated tests** | Fr07ViewSlotsBlackBoxTest, Fr07ViewSlotsWhiteBoxTest, CucumberSuite (FR-07-view-slots.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to see which 30-minute slots of a pitch are free, booked, blocked or past on a given day So that I can pick a time that is actually available_

```gherkin
@FR-07
Feature: FR-07 View available time slots
  As a customer
  I want to see which 30-minute slots of a pitch are free, booked, blocked or past on a given day
  So that I can pick a time that is actually available

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario: Every slot of an empty day is available
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-10"
    Then the response status should be 200
    And the response field "open" should be "true"
    And the response field "slots" should contain 30 items
    And 30 slots should have status "AVAILABLE"

  Scenario: Slots covered by an existing booking are shown as booked
    Given "customer Lina" has booked "Falcon Arena" on "2026-11-10" at "18:00" for 90 minutes
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-10"
    Then 3 slots should have status "BOOKED"
    And 27 slots should have status "AVAILABLE"

  Scenario: Slots during maintenance are shown as blocked
    When I send a GET request to "/api/pitches/{pitch:Eagle Park}/availability?date=2026-11-12"
    Then the response status should be 200
    And 8 slots should have status "BLOCKED"

  Scenario: Slots that already started today are shown as past
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-09"
    Then the response field "slots.0.status" should be "PAST"
    And the response field "slots.1.status" should be "AVAILABLE"

  Scenario: A day on which the facility is closed has no slots
    Given I am logged in as "the administrator"
    And I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "SUNDAY", "open": false, "openTime": "08:00", "closeTime": "23:00"}]
      """
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/availability?date=2026-11-15"
    Then the response status should be 200
    And the response field "open" should be "false"
    And the response field "slots" should contain 0 items
```

**Executed scenarios of FR-07-view-slots.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Every slot of an empty day is available | Scenario | 1 | Passed |
| 2 | Slots covered by an existing booking are shown as booked | Scenario | 1 | Passed |
| 3 | Slots during maintenance are shown as blocked | Scenario | 1 | Passed |
| 4 | Slots that already started today are shown as past | Scenario | 1 | Passed |
| 5 | A day on which the facility is closed has no slots | Scenario | 1 | Passed |

_5 of 5 scenario definitions passed (5 executions including outline examples)._

### 17.2 Table 7-1: Equivalence Partition Test Cases (FR-07)

**Table 7-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-07-01 | Valid class: open future day without bookings | Falcon Arena, date=2026-11-10 | HTTP 200 | HTTP 200 - 30 slots (08:00-23:00), all AVAILABLE | Pass |
| EP-07-02 | Valid class: day with an existing 90-minute booking | Booking 18:00-19:30 exists; Falcon Arena, date=2026-11-10 | HTTP 200 | HTTP 200 - 3 slots BOOKED, 27 AVAILABLE | Pass |
| EP-07-03 | Valid class: day with a maintenance period | Eagle Park, date=2026-11-12 (maintenance 09:00-13:00) | HTTP 200 | HTTP 200 - 8 slots BLOCKED | Pass |
| EP-07-04 | Valid class: facility closed that weekday | Sunday closed; Falcon Arena, date=2026-11-15 | HTTP 200 - message=The facility is closed on this day | HTTP 200 - open=false, no slots | Pass |
| EP-07-05 | Invalid class: date parameter missing | GET /api/pitches/{id}/availability | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-07-06 | Invalid class: inactive pitch | Training Ground B, date=2026-11-10 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsBlackBoxTest._

### 17.3 Table 7-2: 2-BVA Test Cases (FR-07)

**Table 7-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-07-01 | Slot start = now (08:00) vs now + 30 min lead time (08:30) | Falcon Arena, date=2026-11-09, now=08:00 | HTTP 200 | HTTP 200 - 08:00 PAST, 08:30 AVAILABLE | Pass |
| BVA-07-02 | Date = yesterday (today - 1) | Falcon Arena, date=2026-11-08 | HTTP 200 - message=No available slots on this day | HTTP 200 - every slot PAST | Pass |
| BVA-07-03 | Date = today + 30 days (max advance) | Falcon Arena, date=2026-12-09 | HTTP 200 | HTTP 200 - slots AVAILABLE | Pass |
| BVA-07-04 | Date = today + 31 days (max advance + 1) | Falcon Arena, date=2026-12-10 | HTTP 200 - message=No available slots on this day | HTTP 200 - every slot PAST (beyond the booking horizon) | Pass |
| BVA-07-05 | First slot = opening time, last slot ends at closing time | Falcon Arena (08:00-23:00), date=2026-11-10 | HTTP 200 | HTTP 200 - first slot 08:00, last slot 22:30-23:00 | Pass |

_Result: 5 of 5 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsBlackBoxTest._

### 17.4 Table 7-3: Statement Coverage Test Cases (FR-07)

**Table 7-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-07-01 | availability: closed-day statements (open=false, message) | Monday 2026-11-09, facility closed | returns open=false slots=0 The facility is closed on this day | returns open=false slots=0 The facility is closed on this day | Pass |
| SC-07-02 | availability: slot loop statements for every status | today 08:00-11:00, now 08:00, booking 09:00-10:00, maintenance 10:00-10:30 | returns PAST,AVAILABLE,BOOKED,BOOKED,BLOCKED,AVAILABLE | returns PAST,AVAILABLE,BOOKED,BOOKED,BLOCKED,AVAILABLE | Pass |
| SC-07-03 | PitchService.availability: date == null statement | pitch 1, date null | throws 400 VALIDATION_FAILED [date] | throws 400 VALIDATION_FAILED [date] | Pass |
| SC-07-04 | PitchService.availability: inactive pitch filtered -> NOT_FOUND | inactive pitch 1 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-07-05 | PitchService.availability: delegates to AvailabilityService | pitch 1, 2026-11-10 | returns 6 item(s) | returns 6 item(s) | Pass |

_Result: 5 of 5 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsWhiteBoxTest._

### 17.5 Table 7-4: Branch Coverage Test Cases (FR-07)

**Table 7-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-07-01 | operatingWindow: working-hours row missing -> empty | no row for Monday | returns no window | returns no window | Pass |
| BC-07-02 | operatingWindow: close.isAfter(open) -> FALSE | facility 12:00-20:00, pitch 08:00-11:00 | returns no window | returns no window | Pass |
| BC-07-03 | operatingWindow: max/min choose facility times | facility 09:00-10:00, pitch 08:00-11:00 | returns 09:00-10:00 | returns 09:00-10:00 | Pass |
| BC-07-04 | operatingWindow: max/min choose pitch times | facility 08:00-23:00, pitch 08:00-11:00 | returns 08:00-11:00 | returns 08:00-11:00 | Pass |
| BC-07-05 | availability: beyondHorizon -> TRUE (all slots PAST with horizon reason) | date today + 31 days | returns 6 x PAST: Beyond the booking horizon | returns 6 x PAST: Beyond the booking horizon | Pass |
| BC-07-06 | availability: s.isBefore(earliest) -> TRUE, beyondHorizon FALSE | today 08:00 slot (lead 30 min) | returns PAST No longer bookable | returns PAST No longer bookable | Pass |
| BC-07-07 | availability: block != null -> BLOCKED with type and reason | maintenance 10:00-11:00 | returns BLOCKED MAINTENANCE: Turf repair | returns BLOCKED MAINTENANCE: Turf repair | Pass |
| BC-07-08 | availability: anyMatch(AVAILABLE) -> FALSE (fully booked message) | 2026-11-10 fully booked 08:00-11:00 | returns No available slots on this day | returns No available slots on this day | Pass |
| BC-07-09 | availability: anyMatch(AVAILABLE) -> TRUE (message null), slot rate from pricing | 2026-11-10 free day | returns message=null rate=25.00 | returns message=null rate=25.00 | Pass |
| BC-07-10 | overlaps: touching intervals -> FALSE, intersecting -> TRUE | [09:00,10:00) vs [10:00,11:00) and [09:30,10:30) | returns false\|true | returns false\|true | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr07ViewSlotsWhiteBoxTest._

## 18. Requirement #8 — Create a Reservation (FR-08)

### 18.1 Requirement #8 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-08 |
| **Requirement title** | Create a Reservation |
| **Actor(s)** | Customer |
| **Detailed description** | A signed-in customer reserves a pitch by choosing date, start time and duration (and optional notes). The system validates the request against the booking policy, locks the pitch row, re-checks availability, calculates the price, stores the booking with a unique reference (FP-yyMMdd-XXXXX) and an UNPAID cash payment record, and notifies the customer. The booking is PENDING until staff confirm it, or CONFIRMED immediately when auto-confirm is enabled. |
| **Preconditions** | • The customer is signed in with the CUSTOMER role.<br>• The pitch exists and is active. |
| **Business rules** | • Start time on a 30-minute boundary; duration 60-180 minutes in 30-minute steps.<br>• Start at least 30 minutes from now and at most 30 days ahead.<br>• The booking must lie within the effective opening hours.<br>• Notes at most 500 characters.<br>• Staff accounts cannot create customer bookings (HTTP 403). |
| **Implementation** | CustomerController.createBooking, BookingService.create/validateRules/generateReference |
| **Automated tests** | Fr08CreateReservationBlackBoxTest, Fr08CreateReservationWhiteBoxTest, CucumberSuite (FR-08-create-reservation.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to reserve a pitch for a date, start time and duration So that the pitch is held for my game_

```gherkin
@FR-08
Feature: FR-08 Create a reservation
  As a customer
  I want to reserve a pitch for a date, start time and duration
  So that the pitch is held for my game

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer reserves a free slot
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201
    And the response field "status" should be "PENDING"
    And the response field "reference" should start with "FP-261110-"
    And the response field "payment.status" should be "UNPAID"
    And the response field "payment.method" should be "CASH_AT_FACILITY"

  Scenario: Booking is confirmed immediately when auto-confirm is enabled
    Given I am logged in as "the administrator"
    And I send a PUT request to "/api/admin/settings" with:
      """
      {"values": {"booking.auto-confirm": "true"}}
      """
    And I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201
    And the response field "status" should be "CONFIRMED"

  Scenario: A visitor who is not logged in cannot reserve
    Given I am a guest visitor
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: Staff accounts cannot create customer reservations
    Given I am logged in as "the administrator"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: An inactive pitch cannot be reserved
    Given I am logged in as "customer Ahmad"
    When I book "Training Ground B" on "2026-11-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "PITCH_INACTIVE"

  Scenario: A duration that is not a multiple of 30 minutes is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "10:00" for 75 minutes
    Then the response status should be 400
    And the error code should be "INVALID_DURATION"

  Scenario: A reservation outside the pitch opening hours is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Eagle Park" on "2026-11-10" at "08:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "OUTSIDE_OPERATING_HOURS"

  Scenario: A reservation beyond the 30-day booking horizon is rejected
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-12-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "BEYOND_HORIZON"
```

**Executed scenarios of FR-08-create-reservation.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Customer reserves a free slot | Scenario | 1 | Passed |
| 2 | Booking is confirmed immediately when auto-confirm is enabled | Scenario | 1 | Passed |
| 3 | A visitor who is not logged in cannot reserve | Scenario | 1 | Passed |
| 4 | Staff accounts cannot create customer reservations | Scenario | 1 | Passed |
| 5 | An inactive pitch cannot be reserved | Scenario | 1 | Passed |
| 6 | A duration that is not a multiple of 30 minutes is rejected | Scenario | 1 | Passed |
| 7 | A reservation outside the pitch opening hours is rejected | Scenario | 1 | Passed |
| 8 | A reservation beyond the 30-day booking horizon is rejected | Scenario | 1 | Passed |

_8 of 8 scenario definitions passed (8 executions including outline examples)._

### 18.2 Table 8-1: Equivalence Partition Test Cases (FR-08)

**Table 8-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-08-01 | Valid class: customer books a free slot | Falcon Arena, 2026-11-10 18:00, 60 min | HTTP 201 - reference=FP-261110-JS3MB, status=PENDING, totalPrice=28.75 | HTTP 201 - status PENDING, reference FP-261110-XXXXX | Pass |
| EP-08-02 | Invalid class: not logged in | No token; Falcon Arena, 2026-11-10 18:00, 60 min | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-08-03 | Invalid class: staff (non-customer) account | Admin token; Falcon Arena, 2026-11-10 18:00 | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-08-04 | Invalid class: required field missing | startTime omitted | HTTP 400 - VALIDATION_FAILED: Start time is required | HTTP 400 - VALIDATION_FAILED (startTime) | Pass |
| EP-08-05 | Invalid class: pitch is inactive | Training Ground B, 2026-11-10 10:00, 60 min | HTTP 422 - PITCH_INACTIVE: This pitch is currently not accepting bookings | HTTP 422 - PITCH_INACTIVE | Pass |
| EP-08-06 | Invalid class: pitch does not exist | pitchId=999 | HTTP 404 - NOT_FOUND: Pitch not found | HTTP 404 - NOT_FOUND | Pass |
| EP-08-07 | Invalid class: start time not on a 30-minute boundary | startTime=10:15 | HTTP 400 - INVALID_START_TIME: Start time must align to 30-minute slots | HTTP 400 - INVALID_START_TIME | Pass |
| EP-08-08 | Invalid class: before the pitch opens | Eagle Park (opens 09:00), startTime=08:00 | HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (09:00 - 22:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS | Pass |
| EP-08-09 | Valid class: auto-confirm policy enabled | booking.auto-confirm=true; valid request | HTTP 201 - reference=FP-261110-QT3CN, status=CONFIRMED, totalPrice=28.75 | HTTP 201 - status CONFIRMED | Pass |
| EP-08-10 | Invalid class: notes longer than 500 characters | notes=501 chars | HTTP 400 - VALIDATION_FAILED: Notes must not exceed 500 characters | HTTP 400 - VALIDATION_FAILED (notes) | Pass |
| EP-08-11 | Invalid class: duration not a multiple of 30 | duration=75 | HTTP 400 - INVALID_DURATION: Duration must be in steps of 30 minutes | HTTP 400 - INVALID_DURATION | Pass |

_Result: 11 of 11 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationBlackBoxTest._

### 18.3 Table 8-2: 2-BVA Test Cases (FR-08)

**Table 8-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-08-01 | Duration = 30 (min 60 - one step) | duration=30 | HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION | Pass |
| BVA-08-02 | Duration = 60 (min) | duration=60 | HTTP 201 - reference=FP-261110-Y566E, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created | Pass |
| BVA-08-03 | Duration = 180 (max) | duration=180 | HTTP 201 - reference=FP-261110-FTNCK, status=PENDING, totalPrice=65.0 | HTTP 201 - booking created | Pass |
| BVA-08-04 | Duration = 210 (max + one step) | duration=210 | HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION | Pass |
| BVA-08-05 | Start = now (lead time 0 < 30 min) | date=2026-11-09, startTime=08:00 (now 08:00) | HTTP 422 - BOOKING_IN_PAST: Bookings must start at least 30 minutes from now | HTTP 422 - BOOKING_IN_PAST | Pass |
| BVA-08-06 | Start = now + 30 min (minimum lead time) | date=2026-11-09, startTime=08:30 | HTTP 201 - reference=FP-261109-DKWPS, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created | Pass |
| BVA-08-07 | Date = today + 30 days (max advance) | date=2026-12-09 | HTTP 201 - reference=FP-261209-VRM7P, status=PENDING, totalPrice=20.0 | HTTP 201 - booking created | Pass |
| BVA-08-08 | Date = today + 31 days (max advance + 1) | date=2026-12-10 | HTTP 422 - BEYOND_HORIZON: Bookings can be made at most 30 days in advance | HTTP 422 - BEYOND_HORIZON | Pass |
| BVA-08-09 | End time = closing time 23:00 | startTime=22:00, duration=60 | HTTP 201 - reference=FP-261110-JML4V, status=PENDING, totalPrice=25.0 | HTTP 201 - booking created | Pass |
| BVA-08-10 | End time = closing time + 30 min | startTime=22:30, duration=60 | HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (08:00 - 23:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationBlackBoxTest._

### 18.4 Table 8-3: Statement Coverage Test Cases (FR-08)

**Table 8-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-08-01 | create: every success statement (booking, payment, notification, audit) | Falcon 2026-11-10 14:00, 60 min, notes 'Bring bibs' | returns PENDING 25.00 UNPAID CASH_AT_FACILITY ref=true notes=Bring bibs notified=BOOKING_CREATED | returns PENDING 25.00 UNPAID CASH_AT_FACILITY ref=true notes=Bring bibs notified=BOOKING_CREATED | Pass |
| SC-08-02 | requireBookingInputs: every 'errors.put' statement | pitchId/date/startTime/duration all null | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | Pass |
| SC-08-03 | create: notes > 500 statement | notes 501 chars | throws 400 VALIDATION_FAILED [notes] | throws 400 VALIDATION_FAILED [notes] | Pass |
| SC-08-04 | create: customer not found statement | customerId 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-08-05 | create: pitch not found statement | pitchId 42 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-08-06 | create: validateBooking throws before any save | duration 30 (< 60) | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationWhiteBoxTest._

### 18.5 Table 8-4: Branch Coverage Test Cases (FR-08)

**Table 8-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-08-01 | create: req == null -> TRUE for every input | req = null | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, pitchId, startTime] | Pass |
| BC-08-02 | create: notes non-null but empty after trim -> stored as null | notes '   ' | returns notes=null | returns notes=null | Pass |
| BC-08-03 | create: customer.isEnabled() -> FALSE | deactivated customer | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-08-04 | create: role != CUSTOMER -> TRUE | employee account | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-08-05 | create: policy.autoConfirm() -> TRUE (CONFIRMED + confirmation notice) | auto-confirm enabled | returns CONFIRMED BOOKING_CONFIRMED | returns CONFIRMED BOOKING_CONFIRMED | Pass |
| BC-08-06 | validateRules: !pitch.isActive() -> TRUE | inactive pitch | throws 422 PITCH_INACTIVE | throws 422 PITCH_INACTIVE | Pass |
| BC-08-07 | validateRules: duration > max (180) -> TRUE | 210 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| BC-08-08 | validateRules: duration % 30 != 0 -> TRUE | 75 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| BC-08-09 | validateRules: start minute % 30 != 0 -> TRUE | 14:15 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-10 | validateRules: start second != 0 -> TRUE | 14:00:30 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-11 | validateRules: start nano != 0 -> TRUE | 14:00:00.000000001 | throws 400 INVALID_START_TIME | throws 400 INVALID_START_TIME | Pass |
| BC-08-12 | validateRules: start before now + 30 min -> TRUE | today 08:00 (now 08:00) | throws 422 BOOKING_IN_PAST | throws 422 BOOKING_IN_PAST | Pass |
| BC-08-13 | validateRules: start == now + 30 min -> FALSE (allowed) | today 08:30 | returns valid | returns valid | Pass |
| BC-08-14 | validateRules: date after today + 30 days -> TRUE | 2026-12-10 | throws 422 BEYOND_HORIZON | throws 422 BEYOND_HORIZON | Pass |
| BC-08-15 | validateRules: operatingWindow empty -> FACILITY_CLOSED | Tuesday closed | throws 422 FACILITY_CLOSED | throws 422 FACILITY_CLOSED | Pass |
| BC-08-16 | validateRules: start before window open -> TRUE | pitch opens 10:00, start 09:30 | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-17 | validateRules: end after window close -> TRUE | 22:30 + 60 min (close 23:00) | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-18 | validateRules: end date != start date -> TRUE | 22:30 + 120 min (ends 00:30) | throws 422 OUTSIDE_OPERATING_HOURS | throws 422 OUTSIDE_OPERATING_HOURS | Pass |
| BC-08-19 | validateRules: end == close -> all window conditions FALSE | 22:00 + 60 min | returns valid | returns valid | Pass |
| BC-08-20 | generateReference: existsByReference TRUE then FALSE -> second candidate returned | first candidate already used | returns true | returns true | Pass |
| BC-08-21 | generateReference: 10 collisions -> loop exits and throws | every candidate used | throws IllegalStateException | throws IllegalStateException | Pass |
| BC-08-22 | create: booking entity end time and duration derived from request | 14:00, 90 min | returns 2026-11-10T15:30 90 | returns 2026-11-10T15:30 90 | Pass |

_Result: 22 of 22 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr08CreateReservationWhiteBoxTest._

## 19. Requirement #9 — Calculate Booking Price (FR-09)

### 19.1 Requirement #9 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-09 |
| **Requirement title** | Calculate Booking Price |
| **Actor(s)** | Visitor, Customer, Administrator |
| **Detailed description** | The price of a reservation is calculated per 30-minute segment from the pitch hourly rate. For every segment the percentages of all applicable active pricing rules (weekend, peak hour, promotion; global or pitch-specific, optionally limited by days, time window and validity dates) are added and applied. The total is never negative and is rounded half-up to two decimals. Customers can request a quote before booking; administrators manage the pricing rules. |
| **Preconditions** | • The pitch exists. Pricing rules are optional. |
| **Business rules** | • Segment price = hourly rate / 2 x (1 + sum of rule percentages / 100), minimum 0.<br>• Rule percentage must be between -90 and +200; time windows must be aligned and ordered; validity dates ordered.<br>• The stored booking price equals the quoted price at booking time.<br>• Demo rules: Weekend +20% (Fri, Sat), Peak hours +15% (18:00-22:00), Morning saver -20% (Sun-Thu 08:00-12:00). |
| **Implementation** | PublicController.quote, BookingService.quote, PricingService.calculate/ruleApplies/validateRule |
| **Automated tests** | Fr09CalculatePriceBlackBoxTest, Fr09CalculatePriceWhiteBoxTest, CucumberSuite (FR-09-calculate-price.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want the system to calculate the price of a reservation from the pitch rate and pricing rules So that I know the exact amount before I book_

```gherkin
@FR-09
Feature: FR-09 Calculate booking price
  As a customer
  I want the system to calculate the price of a reservation from the pitch rate and pricing rules
  So that I know the exact amount before I book

  Background:
    Given the facility has been reset with its demo data
    And I am a guest visitor

  Scenario Outline: Price quote applies the pitch rate and the matching pricing rules
    When I send a GET request to "/api/pitches/{pitch:<pitch>}/quote?date=<date>&startTime=<time>&duration=<minutes>"
    Then the response status should be 200
    And the response field "totalPrice" should be "<price>"
    And the response field "currency" should be "JOD"

    Examples:
      | pitch         | date       | time  | minutes | price  | rule applied                 |
      | Falcon Arena  | 2026-11-10 | 14:00 | 60      | 25.00  | standard rate                |
      | Falcon Arena  | 2026-11-14 | 14:00 | 60      | 30.00  | weekend +20%                 |
      | Falcon Arena  | 2026-11-10 | 19:00 | 60      | 28.75  | peak hours +15%              |
      | Falcon Arena  | 2026-11-13 | 19:00 | 60      | 33.75  | weekend and peak +35%        |
      | Falcon Arena  | 2026-11-10 | 09:00 | 60      | 20.00  | morning saver promotion -20% |
      | Royal Stadium | 2026-11-10 | 14:00 | 120     | 240.00 | two hours at 120.00/h        |

  Scenario: The created booking stores the same price as the quote
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-13" at "19:00" for 60 minutes
    Then the response status should be 201
    And the response field "totalPrice" should be "33.75"

  Scenario: A quote for a duration that is not allowed is rejected
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/quote?date=2026-11-10&startTime=14:00&duration=45"
    Then the response status should be 400
    And the error code should be "INVALID_DURATION"

  Scenario: A pricing rule added by the administrator changes the quote
    Given I am logged in as "the administrator"
    And I send a POST request to "/api/admin/pricing-rules" with:
      """
      {"name": "Falcon special", "type": "PROMOTION", "pitchId": {pitch:Falcon Arena}, "percentChange": 10}
      """
    And the response status should be 201
    When I send a GET request to "/api/pitches/{pitch:Falcon Arena}/quote?date=2026-11-10&startTime=14:00&duration=60"
    Then the response field "totalPrice" should be "27.50"
```

**Executed scenarios of FR-09-calculate-price.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Price quote applies the pitch rate and the matching pricing rules | Scenario Outline | 6 | Passed |
| 2 | The created booking stores the same price as the quote | Scenario | 1 | Passed |
| 3 | A quote for a duration that is not allowed is rejected | Scenario | 1 | Passed |
| 4 | A pricing rule added by the administrator changes the quote | Scenario | 1 | Passed |

_4 of 4 scenario definitions passed (9 executions including outline examples)._

### 19.2 Table 9-1: Equivalence Partition Test Cases (FR-09)

**Table 9-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-09-01 | Valid class: weekday afternoon, no rule applies (standard rate 25.00/h) | Falcon Arena, 2026-11-10 14:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| EP-09-02 | Valid class: weekend rate (+20%) | Falcon Arena, 2026-11-14 14:00, 60 min | HTTP 200 - totalPrice=30.0, available=true, message=This slot is available | HTTP 200 - totalPrice=30.00 | Pass |
| EP-09-03 | Valid class: peak hours (+15%) | Falcon Arena, 2026-11-10 19:00, 60 min | HTTP 200 - totalPrice=28.75, available=true, message=This slot is available | HTTP 200 - totalPrice=28.75 | Pass |
| EP-09-04 | Valid class: weekend and peak combined (+35%) | Falcon Arena, 2026-11-13 19:00, 60 min | HTTP 200 - totalPrice=33.75, available=true, message=This slot is available | HTTP 200 - totalPrice=33.75 | Pass |
| EP-09-05 | Valid class: promotional discount (-20%) | Falcon Arena, 2026-11-10 09:00, 60 min | HTTP 200 - totalPrice=20.0, available=true, message=This slot is available | HTTP 200 - totalPrice=20.00 | Pass |
| EP-09-06 | Valid class: different pitch price (Royal Stadium 120.00/h), 2 hours | Royal Stadium, 2026-11-10 14:00, 120 min | HTTP 200 - totalPrice=240.0, available=true, message=This slot is available | HTTP 200 - totalPrice=240.00 | Pass |
| EP-09-07 | Invalid class: duration not allowed | Falcon Arena, 2026-11-10 14:00, 45 min | HTTP 400 - INVALID_DURATION: Duration must be between 60 and 180 minutes | HTTP 400 - INVALID_DURATION | Pass |
| EP-09-08 | Valid class: created booking stores the calculated price | Book Falcon Arena, 2026-11-13 19:00, 60 min | HTTP 201 - reference=FP-261113-N9UZM, status=PENDING, totalPrice=33.75 | HTTP 201 - totalPrice=33.75 (same as quote) | Pass |
| EP-09-09 | Valid class: pitch-specific rule added by admin (+10%) | Falcon Arena, 2026-11-10 14:00, 60 min | HTTP 200 - totalPrice=27.5, available=true, message=This slot is available | HTTP 200 - totalPrice=27.50 | Pass |

_Result: 9 of 9 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceBlackBoxTest._

### 19.3 Table 9-2: 2-BVA Test Cases (FR-09)

**Table 9-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-09-01 | Ends exactly when peak starts (17:00-18:00) | Falcon Arena, 2026-11-10 17:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| BVA-09-02 | Last 30 min inside peak (17:30-18:30) | Falcon Arena, 2026-11-10 17:30, 60 min | HTTP 200 - totalPrice=26.88, available=true, message=This slot is available | HTTP 200 - totalPrice=26.88 | Pass |
| BVA-09-03 | First 30 min inside peak (21:30-22:30) | Falcon Arena, 2026-11-10 21:30, 60 min | HTTP 200 - totalPrice=26.88, available=true, message=This slot is available | HTTP 200 - totalPrice=26.88 | Pass |
| BVA-09-04 | Starts exactly when peak ends (22:00-23:00) | Falcon Arena, 2026-11-10 22:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| BVA-09-05 | Promotion covers first 30 min only (11:30-12:30) | Falcon Arena, 2026-11-10 11:30, 60 min | HTTP 200 - totalPrice=22.5, available=true, message=This slot is available | HTTP 200 - totalPrice=22.50 | Pass |
| BVA-09-06 | Starts exactly when promotion ends (12:00-13:00) | Falcon Arena, 2026-11-10 12:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |
| BVA-09-07 | Thursday = last promotion weekday | Falcon Arena, 2026-11-12 10:00, 60 min | HTTP 200 - totalPrice=20.0, available=true, message=This slot is available | HTTP 200 - totalPrice=20.00 | Pass |
| BVA-09-08 | Friday = first weekend day (weekend rate, no promotion) | Falcon Arena, 2026-11-13 10:00, 60 min | HTTP 200 - totalPrice=30.0, available=true, message=This slot is available | HTTP 200 - totalPrice=30.00 | Pass |
| BVA-09-09 | Duration = 180 (max), no rules | Falcon Arena, 2026-11-10 13:00, 180 min | HTTP 200 - totalPrice=75.0, available=true, message=This slot is available | HTTP 200 - totalPrice=75.00 | Pass |
| BVA-09-10 | Duration = 60 (min), no rules | Falcon Arena, 2026-11-10 13:00, 60 min | HTTP 200 - totalPrice=25.0, available=true, message=This slot is available | HTTP 200 - totalPrice=25.00 | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceBlackBoxTest._

### 19.4 Table 9-3: Statement Coverage Test Cases (FR-09)

**Table 9-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-09-01 | calculate: segment loop without applicable rules | Tuesday 14:00, 60 min, rules: weekend, peak | returns 25.00 [] | returns 25.00 [] | Pass |
| SC-09-02 | calculate: rule percentages summed and rule names collected | Saturday 19:00, 60 min (weekend +20%, peak +15%) | returns 33.75 [Weekend, Peak] | returns 33.75 [Weekend, Peak] | Pass |
| SC-09-03 | calculate: duration <= 0 statement | 0 min | throws 400 INVALID_DURATION | throws 400 INVALID_DURATION | Pass |
| SC-09-04 | BookingService.quote: all statements, slot free | pitch 1, Tuesday 21:30, 60 min | returns 26.88 base=25.00 adj=1.88 available=true JOD | returns 26.88 base=25.00 adj=1.88 available=true JOD | Pass |
| SC-09-05 | BookingService.quote: conflict caught, available=false with message | Tuesday 14:00, 60 min, slot booked | returns available=false 25.00 | returns available=false 25.00 | Pass |
| SC-09-06 | createRule/apply: rule saved with normalised values | ' Promo ', PROMOTION, -10.005 % | returns Promo -10.01 active=true All pitches | returns Promo -10.01 active=true All pitches | Pass |
| SC-09-07 | updateRule + deleteRule statements | rule 7 -> 'Promo' -10 %, inactive; then delete | returns Promo active=false deleted | returns Promo active=false deleted | Pass |
| SC-09-08 | listRules: mapping statement | 2 stored rules | returns 2 item(s) | returns 2 item(s) | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceWhiteBoxTest._

### 19.5 Table 9-4: Branch Coverage Test Cases (FR-09)

**Table 9-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-09-01 | ruleApplies: !active -> TRUE | inactive weekend rule, Saturday | returns false | returns false | Pass |
| BC-09-02 | ruleApplies: rule pitch != booking pitch -> TRUE | rule for pitch 2, booking pitch 1 | returns false | returns false | Pass |
| BC-09-03 | ruleApplies: rule pitch == booking pitch -> FALSE (continue) | rule for pitch 1, Saturday | returns true | returns true | Pass |
| BC-09-04 | ruleApplies: days non-empty and day not contained -> TRUE | weekend rule, Tuesday | returns false | returns false | Pass |
| BC-09-05 | ruleApplies: date before validFrom -> TRUE | validFrom 2026-11-15, Saturday 11-14 | returns false | returns false | Pass |
| BC-09-06 | ruleApplies: date after validTo -> TRUE | validTo 2026-11-13, Saturday 11-14 | returns false | returns false | Pass |
| BC-09-07 | ruleApplies: validFrom/validTo set and date inside (both FALSE) | validity 11-14..11-14 | returns true | returns true | Pass |
| BC-09-08 | ruleApplies: time before window start | peak 18-22, 17:30 | returns false | returns false | Pass |
| BC-09-09 | ruleApplies: time == window end (exclusive) | peak 18-22, 22:00 | returns false | returns false | Pass |
| BC-09-10 | ruleApplies: time == window start (inclusive) | peak 18-22, 18:00 | returns true | returns true | Pass |
| BC-09-11 | ruleApplies: start set but end null -> window ignored | start 18:00, end null, 09:00 | returns true | returns true | Pass |
| BC-09-12 | calculate: factor < 0 -> clamped to 0 | rule -150 % | returns 0.00 [Free] | returns 0.00 [Free] | Pass |
| BC-09-13 | calculate: last segment shorter than 30 min (min(30, remaining)) | 45 min at 25.00/h | returns 18.75 [] | returns 18.75 [] | Pass |
| BC-09-14 | calculate: rule applies to some segments only | Tuesday 17:30, 60 min, peak from 18:00 | returns 26.88 [Peak] | returns 26.88 [Peak] | Pass |
| BC-09-15 | validateRule: req == null -> TRUE | null | returns errors [request] | returns errors [request] | Pass |
| BC-09-16 | validateRule: name too short, type null, percent null | name 'ab', type null, percent null | returns errors [name, percentChange, type] | returns errors [name, percentChange, type] | Pass |
| BC-09-17 | validateRule: percent < -90 -> TRUE | -91 | returns errors [percentChange] | returns errors [percentChange] | Pass |
| BC-09-18 | validateRule: percent > 200 -> TRUE | 201 | returns errors [percentChange] | returns errors [percentChange] | Pass |
| BC-09-19 | validateRule: percent == -90 / 200 -> both range checks FALSE | -90 and 200 | returns no errors\|no errors | returns no errors\|no errors | Pass |
| BC-09-20 | validateRule: (start == null) != (end == null) -> TRUE | start 18:00, end null | returns errors [startTime] | returns errors [startTime] | Pass |
| BC-09-21 | validateRule: end not after start -> TRUE | 18:00-18:00 | returns errors [endTime] | returns errors [endTime] | Pass |
| BC-09-22 | validateRule: validTo before validFrom -> TRUE | from 2026-12-01 to 2026-11-30 | returns errors [validTo] | returns errors [validTo] | Pass |
| BC-09-23 | validateRule: PEAK_HOUR && start == null -> TRUE | PEAK_HOUR, no times | returns errors [startTime] | returns errors [startTime] | Pass |
| BC-09-24 | validateRule: WEEKEND && days empty -> TRUE | WEEKEND, days {} | returns errors [days] | returns errors [days] | Pass |
| BC-09-25 | validateRule: every optional field valid (all decisions FALSE) | PEAK_HOUR 18-22, Fri+Sat, 2026-11-01..2026-12-31, +15 % | returns no errors | returns no errors | Pass |
| BC-09-26 | apply: pitchId != null and pitch missing -> NOT_FOUND | pitchId 42 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-09-27 | apply: errors not empty -> VALIDATION_FAILED | percent 500 | throws 400 VALIDATION_FAILED [percentChange] | throws 400 VALIDATION_FAILED [percentChange] | Pass |
| BC-09-28 | updateRule / deleteRule: rule not found | rule 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-09-29 | hourlyRateAt: 60-minute price starting at the slot | Friday 19:00 with weekend+peak | returns 33.75 | returns 33.75 | Pass |

_Result: 29 of 29 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr09CalculatePriceWhiteBoxTest._

## 20. Requirement #10 — Prevent Overlapping Reservations (FR-10)

### 20.1 Requirement #10 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-10 |
| **Requirement title** | Prevent Overlapping Reservations |
| **Actor(s)** | System |
| **Detailed description** | The system guarantees that a pitch is never reserved twice for overlapping time. Booking creation and rescheduling take a pessimistic write lock on the pitch row, then search for overlapping active bookings and blocked periods inside the same transaction. On PostgreSQL an exclusion constraint (btree_gist, tsrange [start, end)) rejects any overlapping active booking even if the application check were bypassed. |
| **Preconditions** | • A booking or blocked period may already exist for the pitch. |
| **Business rules** | • Two intervals overlap when newStart < existingEnd and existingStart < newEnd (touching intervals do not overlap).<br>• Only PENDING, CONFIRMED and COMPLETED bookings occupy a slot; cancelled and rejected bookings free it.<br>• Overlap with a booking returns HTTP 409 SLOT_UNAVAILABLE; overlap with a block returns HTTP 409 SLOT_BLOCKED.<br>• A database constraint violation is reported as HTTP 409 DATA_CONFLICT. |
| **Implementation** | BookingService.create/reschedule/checkConflicts, PitchRepository.findByIdForUpdate, BookingRepository.findOverlapping, V3__booking_overlap_exclusion.sql |
| **Automated tests** | Fr10PreventOverlapBlackBoxTest, Fr10PreventOverlapWhiteBoxTest, CucumberSuite (FR-10-prevent-overlap.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As the facility I want the system to guarantee that a pitch can never be reserved twice for the same time So that customers are never double-booked_

```gherkin
@FR-10
Feature: FR-10 Prevent overlapping reservations
  As the facility
  I want the system to guarantee that a pitch can never be reserved twice for the same time
  So that customers are never double-booked

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    And the administrator has confirmed that booking

  Scenario: The identical slot cannot be booked again
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_UNAVAILABLE"

  Scenario: A booking that partially overlaps is rejected
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "18:30" for 90 minutes
    Then the response status should be 409
    And the error code should be "SLOT_UNAVAILABLE"

  Scenario: A booking that starts exactly when the other ends is accepted
    Given I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-10" at "19:00" for 60 minutes
    Then the response status should be 201

  Scenario: The same time on a different pitch is accepted
    Given I am logged in as "customer Lina"
    When I book "Night Owl Dome" on "2026-11-10" at "18:00" for 60 minutes
    Then the response status should be 201

  Scenario: A slot during maintenance cannot be booked
    Given I am logged in as "customer Lina"
    When I book "Eagle Park" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: Simultaneous requests for the same slot produce exactly one reservation
    When 8 different customers try to book "Royal Stadium" on "2026-11-10" at "20:00" for 60 minutes at the same time
    Then exactly 1 request should succeed and 7 should be rejected with status 409
    And there should be exactly 1 active booking at "Royal Stadium" on "2026-11-10"
```

**Executed scenarios of FR-10-prevent-overlap.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | The identical slot cannot be booked again | Scenario | 1 | Passed |
| 2 | A booking that partially overlaps is rejected | Scenario | 1 | Passed |
| 3 | A booking that starts exactly when the other ends is accepted | Scenario | 1 | Passed |
| 4 | The same time on a different pitch is accepted | Scenario | 1 | Passed |
| 5 | A slot during maintenance cannot be booked | Scenario | 1 | Passed |
| 6 | Simultaneous requests for the same slot produce exactly one reservation | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 20.2 Table 10-1: Equivalence Partition Test Cases (FR-10)

**Table 10-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-10-01 | Invalid class: identical slot already booked | Existing 18:00-19:00; new Falcon Arena 18:00, 60 min | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-10-02 | Invalid class: new booking starts inside an existing one | Existing 18:00-19:00; new 18:30, 90 min | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-10-03 | Invalid class: new booking fully encloses an existing one | Existing 18:00-19:00; new 17:30, 120 min | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-10-04 | Valid class: same time on a different pitch | Existing Falcon 18:00-19:00; new Night Owl Dome 18:00, 60 min | HTTP 201 - reference=FP-261110-WAL49, status=PENDING, totalPrice=34.5 | HTTP 201 - booking created | Pass |
| EP-10-05 | Valid class: overlapping booking was cancelled | Cancelled booking 18:00-19:00; new 18:00, 60 min | HTTP 201 - reference=FP-261110-MAXSX, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| EP-10-06 | Invalid class: overlaps a maintenance period | Eagle Park maintenance 2026-11-12 09:00-13:00; new 10:00, 60 min | HTTP 409 - SLOT_BLOCKED: The pitch is unavailable during the selected time (maintenance: Turf grooming and line re-marking) | HTTP 409 - SLOT_BLOCKED | Pass |
| EP-10-07 | Valid class: overlapping booking was rejected | Rejected booking 18:00-19:00; new 18:00, 60 min | HTTP 201 - reference=FP-261110-SZSBM, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| EP-10-08 | Invalid class: 8 customers request the same slot simultaneously | 8 parallel POST /api/bookings, Royal Stadium 2026-11-10 20:00, 60 min | HTTP 201 - 1 created, 7 conflicts | Exactly 1 booking created (HTTP 201), 7 rejected (HTTP 409); 1 row stored | Pass |
| EP-10-09 | Invalid class: price quote requested for an occupied slot | GET quote Falcon Arena 2026-11-10 18:00, 60 min (taken) | HTTP 200 - totalPrice=28.75, available=false, message=The selected time overlaps an existing reservation. Please choose another slot. | HTTP 200 - available=false with conflict message | Pass |

_Result: 9 of 9 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapBlackBoxTest._

### 20.3 Table 10-2: 2-BVA Test Cases (FR-10)

**Table 10-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-10-01 | New end = existing start (touching, no overlap) | Existing 18:00-19:00; new 17:00-18:00 | HTTP 201 - reference=FP-261110-CXZQJ, status=PENDING, totalPrice=25.0 | HTTP 201 - booking created | Pass |
| BVA-10-02 | New end = existing start + 30 min (overlap 30 min) | Existing 18:00-19:00; new 17:30-18:30 | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| BVA-10-03 | New start = existing end (touching, no overlap) | Existing 18:00-19:00; new 19:00-20:00 | HTTP 201 - reference=FP-261110-SWDQE, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| BVA-10-04 | New start = existing end - 30 min (overlap 30 min) | Existing 18:00-19:00; new 18:30-19:30 | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| BVA-10-05 | New start = maintenance end (13:00) | Eagle Park maintenance 09:00-13:00; new 13:00-14:00 | HTTP 201 - reference=FP-261112-V6S7U, status=PENDING, totalPrice=45.0 | HTTP 201 - booking created | Pass |
| BVA-10-06 | New start = maintenance end - 30 min | Eagle Park maintenance 09:00-13:00; new 12:30-13:30 | HTTP 409 - SLOT_BLOCKED: The pitch is unavailable during the selected time (maintenance: Turf grooming and line re-marking) | HTTP 409 - SLOT_BLOCKED | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapBlackBoxTest._

### 20.4 Table 10-3: Statement Coverage Test Cases (FR-10)

**Table 10-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-10-01 | checkConflicts: both queries empty, method completes | 18:00-19:00, nothing stored | returns no conflict | returns no conflict | Pass |
| SC-10-02 | checkConflicts: clash statement throws SLOT_UNAVAILABLE | 18:00-19:00 vs confirmed 18:00-19:00 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |
| SC-10-03 | checkConflicts: block statement throws SLOT_BLOCKED | 18:00-19:00 inside maintenance 17:00-19:00 | throws 409 SLOT_BLOCKED | throws 409 SLOT_BLOCKED | Pass |
| SC-10-04 | create: pitch row locked, overlap detected, nothing saved | customer 4 books 18:30-19:30 over 18:00-19:00 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapWhiteBoxTest._

### 20.5 Table 10-4: Branch Coverage Test Cases (FR-10)

**Table 10-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-10-01 | checkConflicts: excludeBookingId equals overlapping id -> no clash (reschedule in place) | exclude 11, overlapping booking 11 | returns no conflict | returns no conflict | Pass |
| BC-10-02 | checkConflicts: excludeBookingId differs -> clash | exclude 12, overlapping booking 11 | throws 409 SLOT_UNAVAILABLE | throws 409 SLOT_UNAVAILABLE | Pass |
| BC-10-03 | overlaps: aEnd.isAfter(bStart) -> FALSE (back-to-back) | [17:00,18:00) vs [18:00,19:00) | returns false | returns false | Pass |
| BC-10-04 | overlaps: aStart.isBefore(bEnd) -> FALSE | [19:00,20:00) vs [18:00,19:00) | returns false | returns false | Pass |
| BC-10-05 | overlaps: both conditions TRUE (partial overlap) | [18:30,19:30) vs [18:00,19:00) | returns true | returns true | Pass |
| BC-10-06 | overlaps: interval inside another | [18:00,18:30) vs [17:00,20:00) | returns true | returns true | Pass |
| BC-10-07 | checkConflicts: query restricted to PENDING/CONFIRMED/COMPLETED | 18:00-19:00 | returns [PENDING, CONFIRMED, COMPLETED] | returns [PENDING, CONFIRMED, COMPLETED] | Pass |
| BC-10-08 | validateBooking: rules pass and no conflicts -> completes | Falcon 18:00, 60 min | returns valid | returns valid | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr10PreventOverlapWhiteBoxTest._

## 21. Requirement #11 — View Booking History (FR-11)

### 21.1 Requirement #11 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-11 |
| **Requirement title** | View Booking History |
| **Actor(s)** | Customer |
| **Detailed description** | A signed-in customer lists the own reservations filtered by scope (ALL, UPCOMING, PAST, CANCELLED) and opens a single booking by reference with its payment information. Bookings of other customers are never revealed. |
| **Preconditions** | • The customer is signed in. |
| **Business rules** | • UPCOMING = PENDING or CONFIRMED and not yet ended; PAST = COMPLETED or ended; CANCELLED = CANCELLED or REJECTED.<br>• Upcoming bookings are sorted by start time ascending, the others descending.<br>• References are matched case-insensitively; another customer's reference returns HTTP 404. |
| **Implementation** | CustomerController.myBookings/myBooking, BookingService.myBookings/myBooking/matchesScope |
| **Automated tests** | Fr11BookingHistoryBlackBoxTest, Fr11BookingHistoryWhiteBoxTest, CucumberSuite (FR-11-booking-history.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to see my upcoming, past and cancelled reservations So that I can keep track of my games and payments_

```gherkin
@FR-11
Feature: FR-11 View booking history
  As a customer
  I want to see my upcoming, past and cancelled reservations
  So that I can keep track of my games and payments

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "18:00" for 60 minutes
    And "customer Ahmad" has a COMPLETED booking at "Royal Stadium" starting "2026-11-02T18:00" for 90 minutes with payment PAID
    And "customer Ahmad" has a CANCELLED booking at "Eagle Park" starting "2026-11-20T10:00" for 60 minutes with payment UNPAID
    And I am logged in as "customer Ahmad"

  Scenario: Customer sees all bookings
    When I send a GET request to "/api/bookings/my?scope=ALL"
    Then the response status should be 200
    And the response should contain 3 items

  Scenario Outline: Customer filters the history
    When I send a GET request to "/api/bookings/my?scope=<scope>"
    Then the response status should be 200
    And the response should contain 1 item
    And the response field "0.status" should be "<status>"

    Examples:
      | scope     | status    |
      | UPCOMING  | PENDING   |
      | PAST      | COMPLETED |
      | CANCELLED | CANCELLED |

  Scenario: Another customer's booking is not revealed
    Given "customer Ahmad" has booked "Night Owl Dome" on "2026-11-11" at "18:00" for 60 minutes
    And I am logged in as "customer Lina"
    When I send a GET request to "/api/bookings/{booking}"
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: An unknown history filter is rejected
    When I send a GET request to "/api/bookings/my?scope=FUTURE"
    Then the response status should be 400
    And the error code should be "MALFORMED_REQUEST"
```

**Executed scenarios of FR-11-booking-history.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Customer sees all bookings | Scenario | 1 | Passed |
| 2 | Customer filters the history | Scenario Outline | 3 | Passed |
| 3 | Another customer's booking is not revealed | Scenario | 1 | Passed |
| 4 | An unknown history filter is rejected | Scenario | 1 | Passed |

_4 of 4 scenario definitions passed (6 executions including outline examples)._

### 21.2 Table 11-1: Equivalence Partition Test Cases (FR-11)

**Table 11-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-11-01 | Valid class: all bookings | scope=ALL (3 bookings exist) | HTTP 200 - 3 item(s) | HTTP 200 - 3 booking(s) | Pass |
| EP-11-02 | Valid class: upcoming bookings | scope=UPCOMING | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| EP-11-03 | Valid class: previous bookings | scope=PAST | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| EP-11-04 | Valid class: cancelled bookings | scope=CANCELLED | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| EP-11-05 | Invalid class: another customer's booking reference | Lina requests Ahmad's reference | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND (existence not revealed) | Pass |
| EP-11-06 | Invalid class: unknown scope value | scope=FUTURE | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-11-07 | Invalid class: not logged in | GET /api/bookings/my without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-11-08 | Valid class: own booking by reference (lower case) | GET /api/bookings/fp-261111-y6exz | HTTP 200 - reference=FP-261111-Y6EXZ, status=PENDING, totalPrice=28.75 | HTTP 200 - booking details with payment | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryBlackBoxTest._

### 21.3 Table 11-2: 2-BVA Test Cases (FR-11)

**Table 11-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-11-01 | Confirmed booking ends exactly now (07:00-08:00, now 08:00) | scope=PAST | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| BVA-11-02 | Confirmed booking ends 30 min after now (07:30-08:30) | scope=UPCOMING | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |
| BVA-11-03 | Customer with zero bookings (minimum) | Lina, scope=ALL | HTTP 200 - 0 item(s) | HTTP 200 - 0 booking(s) | Pass |
| BVA-11-04 | Customer with exactly one booking (minimum + 1) | Ahmad, scope=ALL | HTTP 200 - 1 item(s) | HTTP 200 - 1 booking(s) | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryBlackBoxTest._

### 21.4 Table 11-3: Statement Coverage Test Cases (FR-11)

**Table 11-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-11-01 | myBookings: loop adds every booking for scope ALL | scope ALL, 5 bookings | returns 1,2,3,4,5 | returns 1,2,3,4,5 | Pass |
| SC-11-02 | myBookings: UPCOMING filter and sort statements | scope UPCOMING | returns 2,1 | returns 2,1 | Pass |
| SC-11-03 | myBooking: findOwned + mapping statements | ' fp-261110-t0001 ' (own booking) | returns FP-261110-T0001 CONFIRMED cancellable=true | returns FP-261110-T0001 CONFIRMED cancellable=true | Pass |

_Result: 3 of 3 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryWhiteBoxTest._

### 21.5 Table 11-4: Branch Coverage Test Cases (FR-11)

**Table 11-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-11-01 | myBookings: scope == null -> ALL | scope null | returns 5 item(s) | returns 5 item(s) | Pass |
| BC-11-02 | myBookings: classify == PAST filter, no sorting | scope PAST | returns 3 | returns 3 | Pass |
| BC-11-03 | myBookings: classify == CANCELLED filter | scope CANCELLED | returns 4,5 | returns 4,5 | Pass |
| BC-11-04 | classify: status == CANCELLED -> TRUE | CANCELLED, future | returns CANCELLED | returns CANCELLED | Pass |
| BC-11-05 | classify: status == REJECTED -> TRUE | REJECTED, future | returns CANCELLED | returns CANCELLED | Pass |
| BC-11-06 | classify: status == COMPLETED -> TRUE | COMPLETED, future end | returns PAST | returns PAST | Pass |
| BC-11-07 | classify: end.isAfter(now) -> FALSE (end == now) | CONFIRMED ending exactly now | returns PAST | returns PAST | Pass |
| BC-11-08 | classify: end.isAfter(now) -> TRUE | PENDING ending now + 1 min | returns UPCOMING | returns UPCOMING | Pass |
| BC-11-09 | findOwned: owner != customer -> NOT_FOUND (existence not revealed) | reference owned by customer 5 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-11-10 | findOwned: reference == null -> searched as '' -> NOT_FOUND | reference null | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr11BookingHistoryWhiteBoxTest._

## 22. Requirement #12 — Cancel a Booking (FR-12)

### 22.1 Requirement #12 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-12 |
| **Requirement title** | Cancel a Booking |
| **Actor(s)** | Customer |
| **Detailed description** | A customer cancels an own PENDING or CONFIRMED booking up to the cancellation deadline (24 hours before the start) with an optional reason. The slot is released immediately and a cancellation notification is created. |
| **Preconditions** | • The customer is signed in and owns the booking.<br>• The booking is PENDING or CONFIRMED. |
| **Business rules** | • Cancellation is allowed only while start time - now >= 24 hours (HTTP 422 CANCELLATION_DEADLINE_PASSED otherwise).<br>• Completed, rejected or already cancelled bookings cannot be cancelled (HTTP 409 INVALID_STATUS_TRANSITION).<br>• Reason at most 500 characters. |
| **Implementation** | CustomerController.cancel, BookingService.cancelByCustomer, BookingStatus.canTransitionTo |
| **Automated tests** | Fr12CancelBookingBlackBoxTest, Fr12CancelBookingWhiteBoxTest, CucumberSuite (FR-12-cancel-booking.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to cancel my reservation up to 24 hours before it starts So that the slot is released for other players_

```gherkin
@FR-12
Feature: FR-12 Cancel a booking
  As a customer
  I want to cancel my reservation up to 24 hours before it starts
  So that the slot is released for other players

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer cancels a pending booking before the deadline
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 200
    And the response field "status" should be "CANCELLED"

  Scenario: Customer cancels a confirmed booking before the deadline
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And the administrator has confirmed that booking
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 200
    And the response field "status" should be "CANCELLED"

  Scenario: Cancellation is refused less than 24 hours before the start
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-09" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I cancel that booking
    Then the response status should be 422
    And the error code should be "CANCELLATION_DEADLINE_PASSED"

  Scenario: A booking cannot be cancelled twice
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    And I cancel that booking
    When I cancel that booking
    Then the response status should be 409
    And the error code should be "INVALID_STATUS_TRANSITION"

  Scenario: A customer cannot cancel someone else's booking
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Lina"
    When I cancel that booking
    Then the response status should be 404
    And the error code should be "NOT_FOUND"

  Scenario: The cancelled slot becomes available again
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    And I cancel that booking
    And I am logged in as "customer Lina"
    When I book "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    Then the response status should be 201
```

**Executed scenarios of FR-12-cancel-booking.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Customer cancels a pending booking before the deadline | Scenario | 1 | Passed |
| 2 | Customer cancels a confirmed booking before the deadline | Scenario | 1 | Passed |
| 3 | Cancellation is refused less than 24 hours before the start | Scenario | 1 | Passed |
| 4 | A booking cannot be cancelled twice | Scenario | 1 | Passed |
| 5 | A customer cannot cancel someone else's booking | Scenario | 1 | Passed |
| 6 | The cancelled slot becomes available again | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 22.2 Table 12-1: Equivalence Partition Test Cases (FR-12)

**Table 12-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-12-01 | Valid class: own pending booking, before the deadline | Booking 2026-11-12 18:00 (PENDING) | HTTP 200 - reference=FP-261112-DSP8A, status=CANCELLED, totalPrice=28.75 | HTTP 200 - status CANCELLED | Pass |
| EP-12-02 | Valid class: own confirmed booking, before the deadline, no reason | Booking 2026-11-12 18:00 (CONFIRMED) | HTTP 200 - reference=FP-261112-XHRXC, status=CANCELLED, totalPrice=28.75 | HTTP 200 - status CANCELLED | Pass |
| EP-12-03 | Invalid class: booking already cancelled | Cancel the same booking twice | HTTP 409 - INVALID_STATUS_TRANSITION: Only pending or confirmed bookings can be cancelled (current status: CANCELLED) | HTTP 409 - INVALID_STATUS_TRANSITION | Pass |
| EP-12-04 | Invalid class: booking belongs to another customer | Lina cancels Ahmad's booking | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND | Pass |
| EP-12-05 | Invalid class: less than 24 hours before start | Booking today 18:00 (10 h ahead) | HTTP 422 - CANCELLATION_DEADLINE_PASSED: Bookings can only be cancelled at least 24 hours before the start time. Please contact the facility. | HTTP 422 - CANCELLATION_DEADLINE_PASSED | Pass |
| EP-12-06 | Invalid class: booking already completed | Completed booking from 2026-11-02 | HTTP 409 - INVALID_STATUS_TRANSITION: Only pending or confirmed bookings can be cancelled (current status: COMPLETED) | HTTP 409 - INVALID_STATUS_TRANSITION | Pass |
| EP-12-07 | Valid class: cancelled slot can be booked again | Lina books 2026-11-12 18:00 after cancellation | HTTP 201 - reference=FP-261112-G4N4A, status=PENDING, totalPrice=28.75 | HTTP 201 - booking created | Pass |
| EP-12-08 | Invalid class: unknown booking reference | reference=FP-000000-XXXXX | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingBlackBoxTest._

### 22.3 Table 12-2: 2-BVA Test Cases (FR-12)

**Table 12-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-12-01 | Time before start = 24 h (exactly the deadline) | Booking 2026-11-10 08:00 | HTTP 200 - reference=FP-261110-XP5VK, status=CANCELLED, totalPrice=20.0 | HTTP 200 - cancelled | Pass |
| BVA-12-02 | Time before start = 23 h 30 min (deadline - 30 min) | Booking 2026-11-10 07:30 | HTTP 422 - CANCELLATION_DEADLINE_PASSED: Bookings can only be cancelled at least 24 hours before the start time. Please contact the facility. | HTTP 422 - CANCELLATION_DEADLINE_PASSED | Pass |
| BVA-12-03 | Time before start = 24 h 30 min (deadline + 30 min) | Booking 2026-11-10 08:30 | HTTP 200 - reference=FP-261110-GERYF, status=CANCELLED, totalPrice=20.0 | HTTP 200 - cancelled | Pass |
| BVA-12-04 | Reason length = 500 (max) | reason=500 chars | HTTP 200 - reference=FP-261112-VYV43, status=CANCELLED, totalPrice=28.75 | HTTP 200 - cancelled | Pass |
| BVA-12-05 | Reason length = 501 (max + 1) | reason=501 chars | HTTP 400 - VALIDATION_FAILED: Reason must not exceed 500 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |

_Result: 5 of 5 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingBlackBoxTest._

### 22.4 Table 12-3: Statement Coverage Test Cases (FR-12)

**Table 12-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-12-01 | cancelByCustomer: success statements (status, reason, notification, audit) | confirmed booking in 48 h, reason null | returns CANCELLED Cancelled by customer notified=true | returns CANCELLED Cancelled by customer notified=true | Pass |
| SC-12-02 | cancelByCustomer: status not open statement | COMPLETED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| SC-12-03 | cancelByCustomer: deadline statement | start in 23 h (deadline 24 h) | throws 422 CANCELLATION_DEADLINE_PASSED | throws 422 CANCELLATION_DEADLINE_PASSED | Pass |
| SC-12-04 | validateReason: reason > 500 statement | reason 501 chars | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingWhiteBoxTest._

### 22.5 Table 12-4: Branch Coverage Test Cases (FR-12)

**Table 12-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-12-01 | isWithinCancellationWindow: now == start - 24 h -> TRUE | start now + 24 h | returns true | returns true | Pass |
| BC-12-02 | isWithinCancellationWindow: now after deadline -> FALSE | start now + 23 h 59 min | returns false | returns false | Pass |
| BC-12-03 | cancelByCustomer: OPEN.contains(PENDING) -> TRUE | PENDING booking | returns CANCELLED | returns CANCELLED | Pass |
| BC-12-04 | blankToNull: reason not blank -> trimmed reason stored | reason '  Team cancelled  ' | returns Team cancelled | returns Team cancelled | Pass |
| BC-12-05 | blankToNull: reason blank -> default text | reason '   ' | returns Cancelled by customer | returns Cancelled by customer | Pass |
| BC-12-06 | paidNote: payment PAID -> refund sentence appended | booking paid 50.00 | returns true | returns true | Pass |
| BC-12-07 | paidNote: payment UNPAID -> no refund sentence | booking unpaid | returns false | returns false | Pass |
| BC-12-08 | cancelByCustomer: OPEN.contains(REJECTED) -> FALSE | REJECTED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-12-09 | DtoMapper.booking: open status but now after deadline -> cancellable=false | CONFIRMED booking in 10 h | returns cancellable=false deadline=2026-11-08T18:00 | returns cancellable=false deadline=2026-11-08T18:00 | Pass |
| BC-12-10 | validateReason: reason length == 500 -> allowed | reason 500 chars | returns CANCELLED | returns CANCELLED | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr12CancelBookingWhiteBoxTest._

## 23. Requirement #13 — Notifications (FR-13)

### 23.1 Requirement #13 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-13 |
| **Requirement title** | Notifications |
| **Actor(s)** | Customer, Administrator |
| **Detailed description** | Customers receive in-app notifications when they register and when a booking is created, confirmed, rejected, cancelled, rescheduled or completed, and when a payment is confirmed or refunded. Customers list notifications, see the unread count and mark one or all as read. Administrators broadcast announcements to all active customers. |
| **Preconditions** | • The customer is signed in; announcements require the ADMIN role. |
| **Business rules** | • A customer can only read and update own notifications (HTTP 404 otherwise).<br>• Announcement title 3-150 characters and message 5-1000 characters. |
| **Implementation** | CustomerController.notifications/unread/markRead/markAllRead, AdminController.announce, NotificationService |
| **Automated tests** | Fr13NotificationsBlackBoxTest, Fr13NotificationsWhiteBoxTest, CucumberSuite (FR-13-notifications.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a customer I want to receive in-app notifications about my reservations and facility announcements So that I always know the status of my games_

```gherkin
@FR-13
Feature: FR-13 Notifications
  As a customer
  I want to receive in-app notifications about my reservations and facility announcements
  So that I always know the status of my games

  Background:
    Given the facility has been reset with its demo data

  Scenario: Customer sees the welcome and announcement notifications
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/notifications"
    Then the response status should be 200
    And the response should contain 2 items
    And an item should have "type" equal to "WELCOME"

  Scenario: Creating a booking notifies the customer
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    Then "customer Ahmad" should have a notification of type "BOOKING_CREATED"

  Scenario: Confirming a booking notifies the customer
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And the administrator has confirmed that booking
    Then "customer Ahmad" should have a notification of type "BOOKING_CONFIRMED"

  Scenario: Customer marks every notification as read
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "customer Ahmad"
    When I send a GET request to "/api/notifications/unread-count"
    Then the response field "count" should be "2"
    When I send a POST request to "/api/notifications/read-all"
    Then the response status should be 200
    And the response field "updated" should be "2"
    When I send a GET request to "/api/notifications/unread-count"
    Then the response field "count" should be "0"

  Scenario: The administrator sends an announcement to all customers
    Given I am logged in as "the administrator"
    When I send a POST request to "/api/admin/announcements" with:
      """
      {"title": "Floodlights upgraded", "message": "All outdoor pitches now have new LED floodlights."}
      """
    Then the response status should be 200
    And the response field "recipients" should be "8"
    And "customer Lina" should have a notification of type "ANNOUNCEMENT"
```

**Executed scenarios of FR-13-notifications.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Customer sees the welcome and announcement notifications | Scenario | 1 | Passed |
| 2 | Creating a booking notifies the customer | Scenario | 1 | Passed |
| 3 | Confirming a booking notifies the customer | Scenario | 1 | Passed |
| 4 | Customer marks every notification as read | Scenario | 1 | Passed |
| 5 | The administrator sends an announcement to all customers | Scenario | 1 | Passed |

_5 of 5 scenario definitions passed (5 executions including outline examples)._

### 23.2 Table 13-1: Equivalence Partition Test Cases (FR-13)

**Table 13-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-13-01 | Valid class: customer lists notifications | GET /api/notifications (2 seeded: welcome + announcement) | HTTP 200 - 2 item(s) | HTTP 200 - 2 notifications | Pass |
| EP-13-02 | Valid class: booking created | Create booking, then list notifications | HTTP 200 - 3 item(s) | HTTP 200 - list contains BOOKING_CREATED | Pass |
| EP-13-03 | Valid class: booking confirmed by staff | Admin confirms booking, customer lists notifications | HTTP 200 - 4 item(s) | HTTP 200 - list contains BOOKING_CONFIRMED | Pass |
| EP-13-04 | Valid class: mark own notification as read | POST /api/notifications/{own id}/read | HTTP 200 - message=Enjoy 20% off all bookings from 08:00 to 12:00, Sunday to Thursday. | HTTP 200 - read=true | Pass |
| EP-13-05 | Invalid class: notification belongs to another user | Lina marks Ahmad's notification | HTTP 404 - NOT_FOUND: Notification not found | HTTP 404 - NOT_FOUND | Pass |
| EP-13-06 | Valid class: mark all as read | 2 unread (announcement + booking), POST read-all | HTTP 200 - updated=2 | HTTP 200 - updated=2, unread count becomes 0 | Pass |
| EP-13-07 | Valid class: admin sends an announcement | title=Pitch upgrade, message=37 chars | HTTP 200 - recipients=8 | HTTP 200 - recipients=8 (all active customers) | Pass |
| EP-13-08 | Invalid class: employee without admin role | staff@fpms.local sends announcement | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-13-09 | Invalid class: not logged in | GET /api/notifications without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |

_Result: 9 of 9 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsBlackBoxTest._

### 23.3 Table 13-2: 2-BVA Test Cases (FR-13)

**Table 13-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-13-01 | Announcement title length = 2 (min - 1) | title=Hi | HTTP 400 - VALIDATION_FAILED: Title must be between 3 and 150 characters | HTTP 400 - VALIDATION_FAILED (title) | Pass |
| BVA-13-02 | Announcement title length = 3 (min) | title=Hey | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-03 | Announcement title length = 150 (max) | title=150 chars | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-04 | Announcement title length = 151 (max + 1) | title=151 chars | HTTP 400 - VALIDATION_FAILED: Title must be between 3 and 150 characters | HTTP 400 - VALIDATION_FAILED (title) | Pass |
| BVA-13-05 | Announcement message length = 4 (min - 1) | message=abcd | HTTP 400 - VALIDATION_FAILED: Message must be between 5 and 1000 characters | HTTP 400 - VALIDATION_FAILED (message) | Pass |
| BVA-13-06 | Announcement message length = 5 (min) | message=abcde | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-07 | Announcement message length = 1000 (max) | message=1000 chars | HTTP 200 - recipients=8 | HTTP 200 - sent | Pass |
| BVA-13-08 | Announcement message length = 1001 (max + 1) | message=1001 chars | HTTP 400 - VALIDATION_FAILED: Message must be between 5 and 1000 characters | HTTP 400 - VALIDATION_FAILED (message) | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsBlackBoxTest._

### 23.4 Table 13-3: Statement Coverage Test Cases (FR-13)

**Table 13-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-13-01 | notify: every field set and saved | user 4, BOOKING_CREATED, ref FP-261110-T0001 | returns user=4 BOOKING_CREATED read=false ref=FP-261110-T0001 at=2026-11-09T08:00 | returns user=4 BOOKING_CREATED read=false ref=FP-261110-T0001 at=2026-11-09T08:00 | Pass |
| SC-13-02 | list + unreadCount statements | user 4 with 2 notifications (1 unread) | returns list=2 unread=1 first=Booking request received | returns list=2 unread=1 first=Booking request received | Pass |
| SC-13-03 | markRead: found -> read flag set | notification 1 of user 4 | returns read=true | returns read=true | Pass |
| SC-13-04 | markRead: orElseThrow NOT_FOUND statement | notification 9 of another user | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| SC-13-05 | markAllRead: loop sets read on each unread notification | 2 unread | returns 2 both=true | returns 2 both=true | Pass |
| SC-13-06 | announce: validation passes, one notification per active customer, audit | title 'Pitch closed', message 'Closed on Friday' | returns 2 saved=2 | returns 2 saved=2 | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsWhiteBoxTest._

### 23.5 Table 13-4: Branch Coverage Test Cases (FR-13)

**Table 13-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-13-01 | announce: title == null -> '' -> length < 3 | title null, valid message | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-02 | announce: title length < 3 -> TRUE | title 'ab' | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-03 | announce: title length > 150 -> TRUE | title 151 chars | throws 400 VALIDATION_FAILED [title] | throws 400 VALIDATION_FAILED [title] | Pass |
| BC-13-04 | announce: message == null -> '' -> length < 5 | message null | throws 400 VALIDATION_FAILED [message] | throws 400 VALIDATION_FAILED [message] | Pass |
| BC-13-05 | announce: message length > 1000 -> TRUE | message 1001 chars | throws 400 VALIDATION_FAILED [message] | throws 400 VALIDATION_FAILED [message] | Pass |
| BC-13-06 | announce: both checks TRUE, errors non-empty -> nothing sent | title 'ab', message 'abcd' | throws 400 VALIDATION_FAILED [message, title] | throws 400 VALIDATION_FAILED [message, title] | Pass |
| BC-13-07 | announce: title 3 and message 5 -> both checks FALSE | title 'abc', message 'abcde' | returns 2 | returns 2 | Pass |
| BC-13-08 | announce: title 150 and message 1000 -> both checks FALSE | title 150, message 1000 chars | returns 2 | returns 2 | Pass |
| BC-13-09 | announce: zero recipients -> loop body not executed | no active customers | returns 0 | returns 0 | Pass |
| BC-13-10 | markAllRead: empty unread list | no unread notifications | returns 0 | returns 0 | Pass |

_Result: 10 of 10 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr13NotificationsWhiteBoxTest._

## 24. Requirement #14 — Administrator Login and Role-Based Access Control (FR-14)

### 24.1 Requirement #14 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-14 |
| **Requirement title** | Administrator Login and Role-Based Access Control |
| **Actor(s)** | Administrator, Employee |
| **Detailed description** | Staff sign in through the same secure login. Every administration endpoint is protected by role and permission checks: ADMIN has every permission; EMPLOYEE accounts hold an explicit subset of VIEW_BOOKINGS, MANAGE_BOOKINGS, CONFIRM_PAYMENTS, VIEW_SCHEDULE, MANAGE_SCHEDULE, VIEW_CUSTOMERS and VIEW_REPORTS; CUSTOMER accounts cannot use administration functions. Administrators create, update, enable and disable employee accounts. |
| **Preconditions** | • The staff account exists and is enabled. |
| **Business rules** | • No or invalid token: HTTP 401; valid token without the required role or permission: HTTP 403.<br>• Pitch, pricing, employee, settings and announcement management is ADMIN-only.<br>• An administrator cannot deactivate or demote the own account. |
| **Implementation** | SecurityConfig, PermissionService, AppUserPrincipal, UserAdminService |
| **Automated tests** | Fr14AdminAccessBlackBoxTest, Fr14AdminAccessWhiteBoxTest, CucumberSuite (FR-14-admin-access.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As the facility manager I want staff to access only the administration functions their role and permissions allow So that customer data and bookings are protected_

```gherkin
@FR-14
Feature: FR-14 Administrator login and role-based access control
  As the facility manager
  I want staff to access only the administration functions their role and permissions allow
  So that customer data and bookings are protected

  Background:
    Given the facility has been reset with its demo data

  Scenario: The administrator opens the dashboard
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 200
    And the response field "activePitches" should be "5"

  Scenario: A customer cannot open the administration portal
    Given I am logged in as "customer Ahmad"
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: A visitor without a token is asked to authenticate
    Given I am a guest visitor
    When I send a GET request to "/api/admin/dashboard"
    Then the response status should be 401
    And the error code should be "UNAUTHORIZED"

  Scenario: An employee without the manage-bookings permission cannot confirm a booking
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "receptionist Dana"
    When I send a POST request to "/api/admin/bookings/{bookingId}/confirm"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: An employee cannot use administrator-only functions
    Given I am logged in as "employee Rami"
    When I send a GET request to "/api/admin/employees"
    Then the response status should be 403

  Scenario: A new employee gets exactly the permissions granted by the administrator
    Given the administrator has created the employee "analyst@fpms.local" with permissions "VIEW_REPORTS"
    And I am logged in with email "analyst@fpms.local" and password "Employee1"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-09"
    Then the response status should be 200
    When I send a GET request to "/api/admin/bookings"
    Then the response status should be 403
```

**Executed scenarios of FR-14-admin-access.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | The administrator opens the dashboard | Scenario | 1 | Passed |
| 2 | A customer cannot open the administration portal | Scenario | 1 | Passed |
| 3 | A visitor without a token is asked to authenticate | Scenario | 1 | Passed |
| 4 | An employee without the manage-bookings permission cannot confirm a booking | Scenario | 1 | Passed |
| 5 | An employee cannot use administrator-only functions | Scenario | 1 | Passed |
| 6 | A new employee gets exactly the permissions granted by the administrator | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 24.2 Table 14-1: Equivalence Partition Test Cases (FR-14)

**Table 14-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-14-01 | Valid class: administrator opens the dashboard | GET /api/admin/dashboard as admin | HTTP 200 | HTTP 200 - dashboard statistics | Pass |
| EP-14-02 | Invalid class: customer requests an admin endpoint | GET /api/admin/dashboard as customer | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-03 | Invalid class: no token | GET /api/admin/dashboard without token | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-14-04 | Valid class: employee with VIEW_BOOKINGS | GET /api/admin/dashboard as staff@fpms.local | HTTP 200 | HTTP 200 - dashboard statistics | Pass |
| EP-14-05 | Invalid class: employee lacks VIEW_REPORTS | GET /api/admin/reports as staff@fpms.local | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-06 | Invalid class: employee lacks MANAGE_BOOKINGS | reception@fpms.local confirms a booking | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-07 | Invalid class: employee calls an admin-only endpoint | POST /api/admin/pitches as staff | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-14-08 | Invalid class: token signature tampered | admin token with modified signature | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-14-09 | Invalid class: employee deactivated while holding a valid token | staff token used after deactivation | HTTP 401 - UNAUTHORIZED: Authentication is required. Please log in. | HTTP 401 - UNAUTHORIZED | Pass |
| EP-14-10 | Valid class: admin creates an employee with permissions | POST /api/admin/employees role=EMPLOYEE, permissions=[VIEW_BOOKINGS] | HTTP 201 - email=clerk@fpms.local, role=EMPLOYEE | HTTP 201 - employee created | Pass |
| EP-14-11 | Invalid class: admin deactivates own account | PATCH /api/admin/employees/{own id}/status | HTTP 422 - CANNOT_DEACTIVATE_SELF: You cannot deactivate your own account | HTTP 422 - CANNOT_DEACTIVATE_SELF | Pass |

_Result: 11 of 11 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessBlackBoxTest._

### 24.3 Table 14-2: 2-BVA Test Cases (FR-14)

**Table 14-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-14-01 | Employee permissions = 0 | GET /api/admin/bookings | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| BVA-14-02 | Employee permissions = 1 (exactly the required one) | GET /api/admin/bookings | HTTP 200 - totalItems=0 | HTTP 200 - bookings page | Pass |
| BVA-14-03 | Employee permissions = 6 of 7 (all except VIEW_REPORTS) | GET /api/admin/reports | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| BVA-14-04 | Employee permissions = 7 of 7 | GET /api/admin/reports | HTTP 200 | HTTP 200 - report | Pass |
| BVA-14-05 | Admin failed logins = 5 (lock threshold) | 5 wrong passwords then Admin@123 | HTTP 423 - ACCOUNT_LOCKED: Too many failed attempts. The account is locked until 08:15. | HTTP 423 - ACCOUNT_LOCKED | Pass |

_Result: 5 of 5 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessBlackBoxTest._

### 24.4 Table 14-3: Statement Coverage Test Cases (FR-14)

**Table 14-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-14-01 | hasPermission: ADMIN statement returns true | ADMIN, VIEW_REPORTS | returns true | returns true | Pass |
| SC-14-02 | hasPermission: EMPLOYEE statement checks the permission set | EMPLOYEE {VIEW_BOOKINGS}, VIEW_BOOKINGS | returns true | returns true | Pass |
| SC-14-03 | require: denied statement throws FORBIDDEN | CUSTOMER, MANAGE_BOOKINGS | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-14-04 | check: principal extracted, name parsed, permission evaluated | Authentication(EMPLOYEE {VIEW_BOOKINGS}), 'VIEW_BOOKINGS' | returns true | returns true | Pass |
| SC-14-05 | isAdmin: every condition evaluated TRUE | Authentication(ADMIN) | returns true | returns true | Pass |
| SC-14-06 | createEmployee: success statements (user saved with role and permissions) | EMPLOYEE 'Receptionist', {VIEW_BOOKINGS, VIEW_SCHEDULE} | returns dana@fpms.local EMPLOYEE Receptionist [VIEW_BOOKINGS, VIEW_SCHEDULE] | returns dana@fpms.local EMPLOYEE Receptionist [VIEW_BOOKINGS, VIEW_SCHEDULE] | Pass |
| SC-14-07 | updateEmployee: success statements (fields and permissions replaced) | employee 2 -> {MANAGE_BOOKINGS} | returns Rami Khalil EMPLOYEE [MANAGE_BOOKINGS] | returns Rami Khalil EMPLOYEE [MANAGE_BOOKINGS] | Pass |
| SC-14-08 | setStaffEnabled: statements for deactivation by another admin | employee 2, enabled=false | returns enabled=false | returns enabled=false | Pass |

_Result: 8 of 8 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessWhiteBoxTest._

### 24.5 Table 14-4: Branch Coverage Test Cases (FR-14)

**Table 14-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-14-01 | hasPermission: user == null / permission == null -> TRUE | (null, VIEW_BOOKINGS), (ADMIN, null) | returns false\|false | returns false\|false | Pass |
| BC-14-02 | hasPermission: !enabled -> TRUE | disabled ADMIN | returns false | returns false | Pass |
| BC-14-03 | hasPermission: EMPLOYEE with permissions == null | EMPLOYEE, permissions null | returns false | returns false | Pass |
| BC-14-04 | hasPermission: EMPLOYEE without the permission | EMPLOYEE {VIEW_BOOKINGS}, VIEW_REPORTS | returns false | returns false | Pass |
| BC-14-05 | hasPermission: role neither ADMIN nor EMPLOYEE -> final return false | CUSTOMER | returns false | returns false | Pass |
| BC-14-06 | check: authentication null / principal not AppUserPrincipal | null, 'anonymousUser' | returns false\|false | returns false\|false | Pass |
| BC-14-07 | check: Permission.valueOf throws -> false | ADMIN, 'DELETE_EVERYTHING' | returns false | returns false | Pass |
| BC-14-08 | isAdmin: null auth / disabled admin / employee | null, disabled ADMIN, EMPLOYEE | returns false\|false\|false | returns false\|false\|false | Pass |
| BC-14-09 | User.effectivePermissions: ADMIN all / EMPLOYEE empty / CUSTOMER none | ADMIN, EMPLOYEE {}, CUSTOMER | returns 7\|0\|0 | returns 7\|0\|0 | Pass |
| BC-14-10 | AppUserPrincipal: authorities include PERM_*, isStaff per role | EMPLOYEE {VIEW_BOOKINGS}, CUSTOMER | returns [ROLE_EMPLOYEE, PERM_VIEW_BOOKINGS] staff=true\|false | returns [ROLE_EMPLOYEE, PERM_VIEW_BOOKINGS] staff=true\|false | Pass |
| BC-14-11 | createEmployee: req == null -> TRUE | null | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| BC-14-12 | createEmployee: role CUSTOMER and job title > 80 -> errors | role CUSTOMER, title 81 chars | throws 400 VALIDATION_FAILED [jobTitle, role] | throws 400 VALIDATION_FAILED [jobTitle, role] | Pass |
| BC-14-13 | createEmployee: existsByEmail -> TRUE | existing e-mail | throws 409 EMAIL_IN_USE | throws 409 EMAIL_IN_USE | Pass |
| BC-14-14 | permissionsFor: ADMIN -> empty set; null requested -> empty set | (ADMIN, {VIEW_REPORTS}), (EMPLOYEE, null) | returns []\|[] | returns []\|[] | Pass |
| BC-14-15 | updateEmployee: own account and role != ADMIN -> error | admin 1 changes own role to EMPLOYEE | throws 400 VALIDATION_FAILED [role] | throws 400 VALIDATION_FAILED [role] | Pass |
| BC-14-16 | updateEmployee: req == null -> TRUE | employee 2, null body | throws 400 MALFORMED_REQUEST | throws 400 MALFORMED_REQUEST | Pass |
| BC-14-17 | findStaff: role == CUSTOMER filtered -> NOT_FOUND | id 4 (customer) | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-14-18 | setStaffEnabled: own account && !enabled -> TRUE | admin 1 deactivates self | throws 422 CANNOT_DEACTIVATE_SELF | throws 422 CANNOT_DEACTIVATE_SELF | Pass |
| BC-14-19 | setStaffEnabled: own account but enabled=true -> allowed | admin 1 enabled=true | returns enabled=true | returns enabled=true | Pass |
| BC-14-20 | customers: require(VIEW_CUSTOMERS) fails for employee without it | EMPLOYEE {VIEW_BOOKINGS} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |

_Result: 20 of 20 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr14AdminAccessWhiteBoxTest._

## 25. Requirement #15 — Manage Pitches (FR-15)

### 25.1 Requirement #15 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-15 |
| **Requirement title** | Manage Pitches |
| **Actor(s)** | Administrator |
| **Detailed description** | The administrator creates, edits, activates, deactivates and deletes pitches and manages their images (PNG, JPEG or WEBP up to 5 MB, verified by file signature). |
| **Preconditions** | • The administrator is signed in. |
| **Business rules** | • Name 3-100 characters and unique (case-insensitive); description 10-2000; location 3-200.<br>• Hourly price 10.00-1000.00; capacity at least the minimum players of the size and at most 30.<br>• Opening times aligned to 30 minutes, closing after opening, open period at least 60 minutes.<br>• A pitch with upcoming bookings cannot be deleted; a pitch with booking history should be deactivated instead. |
| **Implementation** | AdminController pitch endpoints, PitchService.create/update/setActive/delete, ImageStorageService |
| **Automated tests** | Fr15ManagePitchesBlackBoxTest, Fr15ManagePitchesWhiteBoxTest, CucumberSuite (FR-15-manage-pitches.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As the administrator I want to add, edit, deactivate and delete pitches So that the catalogue always reflects the real facility_

```gherkin
@FR-15
Feature: FR-15 Manage pitches
  As the administrator
  I want to add, edit, deactivate and delete pitches
  So that the catalogue always reflects the real facility

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: The administrator adds a new pitch
    When I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "Practice Cage", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING", "FLOODLIGHTS"], "active": true}
      """
    Then the response status should be 201
    And the response field "name" should be "Practice Cage"
    And the response field "hourlyPrice" should be "30.00"

  Scenario: A pitch name must be unique
    When I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "falcon arena", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING"], "active": true}
      """
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "name"

  Scenario: The administrator changes the hourly price
    When I send a PUT request to "/api/admin/pitches/{pitch:Falcon Arena}" with:
      """
      {"name": "Falcon Arena", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 27.50,
       "openTime": "08:00", "closeTime": "23:00", "facilities": ["PARKING", "FLOODLIGHTS"], "active": true}
      """
    Then the response status should be 200
    And the response field "hourlyPrice" should be "27.50"

  Scenario: A deactivated pitch can no longer be booked
    When I send a PATCH request to "/api/admin/pitches/{pitch:Royal Stadium}/status" with:
      """
      {"enabled": false}
      """
    Then the response status should be 200
    And the response field "active" should be "false"
    Given I am logged in as "customer Ahmad"
    When I book "Royal Stadium" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "PITCH_INACTIVE"

  Scenario: A pitch with upcoming bookings cannot be deleted
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    When I send a DELETE request to "/api/admin/pitches/{pitch:Falcon Arena}"
    Then the response status should be 409
    And the error code should be "PITCH_HAS_UPCOMING_BOOKINGS"

  Scenario: A new pitch without bookings can be deleted
    Given I send a POST request to "/api/admin/pitches" with:
      """
      {"name": "Temporary Pitch", "description": "A brand new practice pitch for testing.", "location": "Test Wing",
       "size": "FIVE_A_SIDE", "surface": "ARTIFICIAL_TURF", "capacity": 12, "hourlyPrice": 30.00,
       "openTime": "09:00", "closeTime": "21:00", "facilities": ["PARKING"], "active": true}
      """
    And I remember the response field "id" as "newPitch"
    When I send a DELETE request to "/api/admin/pitches/{saved:newPitch}"
    Then the response status should be 204
```

**Executed scenarios of FR-15-manage-pitches.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | The administrator adds a new pitch | Scenario | 1 | Passed |
| 2 | A pitch name must be unique | Scenario | 1 | Passed |
| 3 | The administrator changes the hourly price | Scenario | 1 | Passed |
| 4 | A deactivated pitch can no longer be booked | Scenario | 1 | Passed |
| 5 | A pitch with upcoming bookings cannot be deleted | Scenario | 1 | Passed |
| 6 | A new pitch without bookings can be deleted | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 25.2 Table 15-1: Equivalence Partition Test Cases (FR-15)

**Table 15-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-15-01 | Valid class: all pitch fields valid | name=Practice Cage, 5-a-side, capacity 12, 30.00/h, 09:00-21:00 | HTTP 201 - name=Practice Cage, active=true, hourlyPrice=30.0 | HTTP 201 - pitch created | Pass |
| EP-15-02 | Invalid class: name already used | name=falcon arena (case-insensitive duplicate) | HTTP 400 - VALIDATION_FAILED: A pitch with this name already exists | HTTP 400 - VALIDATION_FAILED (name) | Pass |
| EP-15-03 | Invalid class: size missing | size=null | HTTP 400 - VALIDATION_FAILED: Pitch size is required | HTTP 400 - VALIDATION_FAILED (size) | Pass |
| EP-15-04 | Valid class: update hourly price | Falcon Arena hourlyPrice 25.00 -> 27.50 | HTTP 200 - name=Falcon Arena, active=true, hourlyPrice=27.5 | HTTP 200 - hourlyPrice=27.50 | Pass |
| EP-15-05 | Valid class: deactivate a pitch | PATCH status enabled=false (Royal Stadium) | HTTP 200 - name=Royal Stadium, active=false, hourlyPrice=120.0 | HTTP 200 - active=false; booking it is refused | Pass |
| EP-15-06 | Valid class: delete a pitch without bookings | DELETE new pitch | HTTP 204 | HTTP 204 - deleted | Pass |
| EP-15-07 | Invalid class: pitch has upcoming bookings | DELETE Falcon Arena (booking 2026-11-12) | HTTP 409 - PITCH_HAS_UPCOMING_BOOKINGS: This pitch has upcoming reservations. Cancel or complete them before deleting. | HTTP 409 - PITCH_HAS_UPCOMING_BOOKINGS | Pass |
| EP-15-08 | Invalid class: pitch has booking history only | DELETE Olive Grove Pitch (completed booking) | HTTP 409 - PITCH_HAS_HISTORY: This pitch has booking history that must be kept for reports. Deactivate it instead. | HTTP 409 - PITCH_HAS_HISTORY | Pass |
| EP-15-09 | Valid class: upload PNG image | file=pitch.png (PNG signature) | HTTP 201 | HTTP 201 - image stored under /uploads/ | Pass |
| EP-15-10 | Invalid class: upload a non-image file | file=notes.txt (text/plain) | HTTP 400 - UNSUPPORTED_FILE_TYPE: Only JPEG, PNG and WEBP images are allowed | HTTP 400 - UNSUPPORTED_FILE_TYPE | Pass |
| EP-15-11 | Invalid class: text content declared as image/png | file=fake.png with text bytes | HTTP 400 - UNSUPPORTED_FILE_TYPE: The file content is not a valid image | HTTP 400 - UNSUPPORTED_FILE_TYPE | Pass |
| EP-15-12 | Invalid class: closing time before opening time | open=20:00, close=09:00 | HTTP 400 - VALIDATION_FAILED: Closing time must be after opening time | HTTP 400 - VALIDATION_FAILED (closeTime) | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesBlackBoxTest._

### 25.3 Table 15-2: 2-BVA Test Cases (FR-15)

**Table 15-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-15-01 | Hourly price = 9.99 (min - 0.01) | hourlyPrice=9.99 | HTTP 400 - VALIDATION_FAILED: Hourly price must be between 10.00 and 1000.00 | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-02 | Hourly price = 10.00 (min) | hourlyPrice=10.00 | HTTP 201 - name=Price Min, active=true, hourlyPrice=10.0 | HTTP 201 - created | Pass |
| BVA-15-03 | Hourly price = 1000.00 (max) | hourlyPrice=1000.00 | HTTP 201 - name=Price Max, active=true, hourlyPrice=1000.0 | HTTP 201 - created | Pass |
| BVA-15-04 | Hourly price = 1000.01 (max + 0.01) | hourlyPrice=1000.01 | HTTP 400 - VALIDATION_FAILED: Hourly price must be between 10.00 and 1000.00 | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-05 | Capacity = 9 for 5-a-side (min 10 - 1) | capacity=9 | HTTP 400 - VALIDATION_FAILED: Capacity for a 5-a-side pitch must be between 10 and 30 players | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-06 | Capacity = 10 for 5-a-side (min) | capacity=10 | HTTP 201 - name=Cap Min, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |
| BVA-15-07 | Capacity = 30 (max) | capacity=30 | HTTP 201 - name=Cap Max, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |
| BVA-15-08 | Capacity = 31 (max + 1) | capacity=31 | HTTP 400 - VALIDATION_FAILED: Capacity for a 5-a-side pitch must be between 10 and 30 players | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-09 | Name length = 2 (min - 1) | name=AB | HTTP 400 - VALIDATION_FAILED: Name must be between 3 and 100 characters | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-10 | Name length = 3 (min) | name=ABC | HTTP 201 - name=ABC, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |
| BVA-15-11 | Opening period = 30 min (min 60 - 30) | open=09:00, close=09:30 | HTTP 400 - VALIDATION_FAILED: The pitch must be open for at least 60 minutes | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-15-12 | Opening period = 60 min (min) | open=09:00, close=10:00 | HTTP 201 - name=One Hour, active=true, hourlyPrice=30.0 | HTTP 201 - created | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesBlackBoxTest._

### 25.4 Table 15-3: Statement Coverage Test Cases (FR-15)

**Table 15-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-15-01 | validate: all checks pass, empty error map | Cedar Court, 5-a-side, 12, 35.00, 08:00-22:00 | returns no errors | returns no errors | Pass |
| SC-15-02 | validate: req == null statement | null | returns errors [request] | returns errors [request] | Pass |
| SC-15-03 | create: success statements (apply, save, audit, details) | valid form | returns 10 Cedar Court 35.00 active=true [PARKING] | returns 10 Cedar Court 35.00 active=true [PARKING] | Pass |
| SC-15-04 | update: success statements | pitch 1 -> 'Falcon Arena II', 30.00 | returns Falcon Arena II 30.00 | returns Falcon Arena II 30.00 | Pass |
| SC-15-05 | setActive: deactivate statements | pitch 1, active=false | returns active=false | returns active=false | Pass |
| SC-15-06 | delete: no bookings -> local images removed and pitch deleted | pitch 1 with 1 uploaded image | returns deleted | returns deleted | Pass |
| SC-15-07 | addImage: stored, appended, saved | PNG upload, caption ' Goal end ' | returns /uploads/pitch-new.png Goal end | returns /uploads/pitch-new.png Goal end | Pass |
| SC-15-08 | deleteImage: removed from pitch and storage | pitch 1, image 5 | returns images=0 | returns images=0 | Pass |
| SC-15-09 | ImageStorageService.store: all statements for a valid PNG | image/png, PNG signature | returns /uploads/pitch-<uuid>.png exists=true | returns /uploads/pitch-<uuid>.png exists=true | Pass |

_Result: 9 of 9 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesWhiteBoxTest._

### 25.5 Table 15-4: Branch Coverage Test Cases (FR-15)

**Table 15-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-15-01 | checkLength: value null / too short / too long | name null, description 'short', location 201 chars | returns errors [description, location, name] | returns errors [description, location, name] | Pass |
| BC-15-02 | validate: size null, surface null, capacity null | size/surface/capacity null | returns errors [capacity, size, surface] | returns errors [capacity, size, surface] | Pass |
| BC-15-03 | validate: capacity < size minimum -> TRUE | 7-a-side, capacity 13 (min 14) | returns errors [capacity] | returns errors [capacity] | Pass |
| BC-15-04 | validate: capacity > 30 -> TRUE | capacity 31 | returns errors [capacity] | returns errors [capacity] | Pass |
| BC-15-05 | validate: capacity set but size null -> range check skipped | size null, capacity 99 | returns errors [size] | returns errors [size] | Pass |
| BC-15-06 | validate: hourlyPrice == null -> TRUE | price null | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-07 | validate: price < 10.00 -> TRUE | 9.99 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-08 | validate: price > 1000.00 -> TRUE | 1000.01 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-09 | validate: more than 2 decimals -> TRUE | 35.125 | returns errors [hourlyPrice] | returns errors [hourlyPrice] | Pass |
| BC-15-10 | validate: openTime/closeTime null -> TRUE | open null | returns errors [openTime] | returns errors [openTime] | Pass |
| BC-15-11 | validate: time not on the hour/half hour -> TRUE | open 08:15 | returns errors [openTime] | returns errors [openTime] | Pass |
| BC-15-12 | validate: close not after open -> TRUE | 22:00-08:00 | returns errors [closeTime] | returns errors [closeTime] | Pass |
| BC-15-13 | validate: open < 60 minutes -> TRUE | 08:00-08:30 | returns errors [closeTime] | returns errors [closeTime] | Pass |
| BC-15-14 | create: existsByNameIgnoreCase -> TRUE | name of an existing pitch | throws 400 VALIDATION_FAILED [name] | throws 400 VALIDATION_FAILED [name] | Pass |
| BC-15-15 | update: existsByNameIgnoreCaseAndIdNot -> TRUE | pitch 1 renamed to another pitch's name | throws 400 VALIDATION_FAILED [name] | throws 400 VALIDATION_FAILED [name] | Pass |
| BC-15-16 | update: pitch not found | pitch 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-15-17 | apply: facilities == null -> empty; active != null -> applied | facilities null, active false | returns active=false facilities=[] | returns active=false facilities=[] | Pass |
| BC-15-18 | delete: upcoming bookings exist -> TRUE | pitch 1 with an upcoming booking | throws 409 PITCH_HAS_UPCOMING_BOOKINGS | throws 409 PITCH_HAS_UPCOMING_BOOKINGS | Pass |
| BC-15-19 | delete: booking history exists -> TRUE | pitch 1 with past bookings only | throws 409 PITCH_HAS_HISTORY | throws 409 PITCH_HAS_HISTORY | Pass |
| BC-15-20 | addImage: images >= 8 -> TRUE | pitch with 8 images | throws 422 TOO_MANY_IMAGES | throws 422 TOO_MANY_IMAGES | Pass |
| BC-15-21 | addImage: caption > 150 -> TRUE | caption 151 chars | throws 400 VALIDATION_FAILED [caption] | throws 400 VALIDATION_FAILED [caption] | Pass |
| BC-15-22 | addImage: caption blank -> null | caption '  ' | returns caption=null | returns caption=null | Pass |
| BC-15-23 | deleteImage: image id not on pitch -> NOT_FOUND | pitch 1, image 77 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-15-24 | store: file null / empty -> FILE_REQUIRED | null and 0-byte file | returns FILE_REQUIRED\|FILE_REQUIRED | returns FILE_REQUIRED\|FILE_REQUIRED | Pass |
| BC-15-25 | store: size > 5 MB -> FILE_TOO_LARGE | 5 MB + 1 byte | throws 400 FILE_TOO_LARGE | throws 400 FILE_TOO_LARGE | Pass |
| BC-15-26 | store: content type not allowed / null -> UNSUPPORTED_FILE_TYPE | image/gif and null type | returns UNSUPPORTED_FILE_TYPE\|UNSUPPORTED_FILE_TYPE | returns UNSUPPORTED_FILE_TYPE\|UNSUPPORTED_FILE_TYPE | Pass |
| BC-15-27 | store: signature does not match declared type | image/png with JPEG bytes | throws 400 UNSUPPORTED_FILE_TYPE | throws 400 UNSUPPORTED_FILE_TYPE | Pass |
| BC-15-28 | store / matchesSignature: .jpg and .webp branches TRUE | image/jpeg JPEG bytes, image/webp RIFF/WEBP | returns .jpg\|.webp | returns .jpg\|.webp | Pass |
| BC-15-29 | matchesSignature: header < 4 bytes / short webp / unknown extension -> false | 2-byte header, 8-byte RIFF, '.gif' | returns false\|false\|false | returns false\|false\|false | Pass |
| BC-15-30 | deleteIfLocal: null / external URL / path traversal ignored; local file deleted | null, '/images/a.svg', '/uploads/../secret.txt', '/uploads/pitch-old.png' | returns exists=false | returns exists=false | Pass |
| BC-15-31 | ImageStorageService constructor: uploads config absent -> ./data/uploads | uploads = null | returns true | returns true | Pass |

_Result: 31 of 31 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr15ManagePitchesWhiteBoxTest._

## 26. Requirement #16 — Manage Booking Requests (FR-16)

### 26.1 Requirement #16 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-16 |
| **Requirement title** | Manage Booking Requests |
| **Actor(s)** | Administrator, Employee (MANAGE_BOOKINGS / VIEW_BOOKINGS) |
| **Detailed description** | Staff search and filter reservations (reference, customer, pitch, status, date range, paging), confirm or reject pending requests, cancel bookings on behalf of the facility, mark bookings that took place as completed, and reschedule bookings to a free slot with automatic re-pricing. Customers are notified of every change. |
| **Preconditions** | • The staff member is signed in with VIEW_BOOKINGS (search) or MANAGE_BOOKINGS (changes). |
| **Business rules** | • Allowed transitions: PENDING to CONFIRMED, REJECTED or CANCELLED; CONFIRMED to COMPLETED or CANCELLED.<br>• Rejection and staff cancellation require a reason of at most 500 characters.<br>• A booking can be completed only after it has started.<br>• Rescheduling follows all FR-08 and FR-10 rules; an unpaid payment amount follows the new price.<br>• Page size is clamped to 1-100. |
| **Implementation** | AdminController booking endpoints, BookingService.search/confirm/reject/cancelByStaff/complete/reschedule |
| **Automated tests** | Fr16ManageBookingRequestsBlackBoxTest, Fr16ManageBookingsWhiteBoxTest, CucumberSuite (FR-16-manage-booking-requests.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a staff member with booking permissions I want to confirm, reject, cancel, complete, reschedule and search reservations So that every booking request is handled correctly_

```gherkin
@FR-16
Feature: FR-16 Manage booking requests
  As a staff member with booking permissions
  I want to confirm, reject, cancel, complete, reschedule and search reservations
  So that every booking request is handled correctly

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    And I am logged in as "the administrator"

  Scenario: Staff confirm a pending booking and the customer is informed
    When I send a POST request to "/api/admin/bookings/{bookingId}/confirm"
    Then the response status should be 200
    And the response field "status" should be "CONFIRMED"
    And "customer Ahmad" should have a notification of type "BOOKING_CONFIRMED"

  Scenario: Staff reject a pending booking with a reason
    When I send a POST request to "/api/admin/bookings/{bookingId}/reject" with:
      """
      {"reason": "Pitch reserved for a tournament"}
      """
    Then the response status should be 200
    And the response field "status" should be "REJECTED"
    And the response field "statusReason" should be "Pitch reserved for a tournament"

  Scenario: A rejection without a reason is refused
    When I send a POST request to "/api/admin/bookings/{bookingId}/reject"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"
    And the field errors should include "reason"

  Scenario: A booking that has not started cannot be completed
    Given the administrator has confirmed that booking
    When I send a POST request to "/api/admin/bookings/{bookingId}/complete"
    Then the response status should be 422
    And the error code should be "BOOKING_NOT_STARTED"

  Scenario: Staff reschedule a booking to a free slot and the price is recalculated
    When I send a POST request to "/api/admin/bookings/{bookingId}/reschedule" with:
      """
      {"date": "2026-11-12", "startTime": "14:00", "durationMinutes": 90}
      """
    Then the response status should be 200
    And the response field "startTime" should start with "2026-11-12T14:00"
    And the response field "totalPrice" should be "37.50"

  Scenario: Staff search bookings by reference
    When I send a GET request to "/api/admin/bookings?q={booking}"
    Then the response status should be 200
    And the response field "totalItems" should be "1"
    And the response field "items.0.reference" should be "{booking}"
```

**Executed scenarios of FR-16-manage-booking-requests.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Staff confirm a pending booking and the customer is informed | Scenario | 1 | Passed |
| 2 | Staff reject a pending booking with a reason | Scenario | 1 | Passed |
| 3 | A rejection without a reason is refused | Scenario | 1 | Passed |
| 4 | A booking that has not started cannot be completed | Scenario | 1 | Passed |
| 5 | Staff reschedule a booking to a free slot and the price is recalculated | Scenario | 1 | Passed |
| 6 | Staff search bookings by reference | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 26.2 Table 16-1: Equivalence Partition Test Cases (FR-16)

**Table 16-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-16-01 | Valid class: confirm a pending booking | POST confirm (PENDING) | HTTP 200 - reference=FP-261112-UKZXX, status=CONFIRMED, totalPrice=28.75 | HTTP 200 - status CONFIRMED | Pass |
| EP-16-02 | Valid class: reject a pending booking with a reason | POST reject reason=Pitch reserved... | HTTP 200 - reference=FP-261112-5ZYE8, status=REJECTED, totalPrice=28.75 | HTTP 200 - status REJECTED | Pass |
| EP-16-03 | Invalid class: reject without a reason | POST reject (no body) | HTTP 400 - VALIDATION_FAILED: A reason is required | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| EP-16-04 | Invalid class: confirm a cancelled booking | POST confirm (CANCELLED) | HTTP 409 - INVALID_STATUS_TRANSITION: Cannot change booking status from CANCELLED to CONFIRMED | HTTP 409 - INVALID_STATUS_TRANSITION | Pass |
| EP-16-05 | Valid class: staff cancels a confirmed booking with a reason | POST cancel reason=Floodlight failure | HTTP 200 - reference=FP-261112-P2HFG, status=CANCELLED, totalPrice=28.75 | HTTP 200 - status CANCELLED | Pass |
| EP-16-06 | Invalid class: complete a booking that has not started | POST complete (starts 2026-11-12) | HTTP 422 - BOOKING_NOT_STARTED: A booking can only be completed after its start time | HTTP 422 - BOOKING_NOT_STARTED | Pass |
| EP-16-07 | Valid class: complete a confirmed booking that took place | POST complete (2026-11-08 18:00) | HTTP 200 - reference=FP-T00016, status=COMPLETED, totalPrice=50.0 | HTTP 200 - status COMPLETED | Pass |
| EP-16-08 | Valid class: search by booking reference | q=FP-261112-X5T7V | HTTP 200 - totalItems=1 | HTTP 200 - totalItems=1 | Pass |
| EP-16-09 | Valid class: filter by status | status=PENDING (2 pending bookings) | HTTP 200 - totalItems=2 | HTTP 200 - totalItems=2 | Pass |
| EP-16-10 | Valid class: reschedule to a free slot | new time 2026-11-12 14:00, 90 min | HTTP 200 - reference=FP-261112-63EZR, status=PENDING, totalPrice=37.5 | HTTP 200 - new time, totalPrice=37.50 | Pass |
| EP-16-11 | Invalid class: reschedule into an occupied slot | move to 2026-11-12 20:00 (taken) | HTTP 409 - SLOT_UNAVAILABLE: The selected time overlaps an existing reservation. Please choose another slot. | HTTP 409 - SLOT_UNAVAILABLE | Pass |
| EP-16-12 | Invalid class: booking id does not exist | POST /api/admin/bookings/9999/confirm | HTTP 404 - NOT_FOUND: Booking not found | HTTP 404 - NOT_FOUND | Pass |

_Result: 12 of 12 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingRequestsBlackBoxTest._

### 26.3 Table 16-2: 2-BVA Test Cases (FR-16)

**Table 16-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-16-01 | Page size = 0 (min 1 - 1) | size=0 | HTTP 200 - totalItems=0 | HTTP 200 - size clamped to 1 | Pass |
| BVA-16-02 | Page size = 100 (max) | size=100 | HTTP 200 - totalItems=0 | HTTP 200 - size 100 | Pass |
| BVA-16-03 | Page size = 101 (max + 1) | size=101 | HTTP 200 - totalItems=0 | HTTP 200 - size clamped to 100 | Pass |
| BVA-16-04 | Complete when start time = now (08:00) | booking 2026-11-09 08:00 | HTTP 200 - reference=FP-T00014, status=COMPLETED, totalPrice=50.0 | HTTP 200 - COMPLETED | Pass |
| BVA-16-05 | Complete when start time = now + 30 min | booking 2026-11-09 08:30 | HTTP 422 - BOOKING_NOT_STARTED: A booking can only be completed after its start time | HTTP 422 - BOOKING_NOT_STARTED | Pass |
| BVA-16-06 | Reject reason length = 500 (max) | reason=500 chars | HTTP 200 - reference=FP-261112-TVCCX, status=REJECTED, totalPrice=28.75 | HTTP 200 - REJECTED | Pass |
| BVA-16-07 | Reject reason length = 501 (max + 1) | reason=501 chars | HTTP 400 - VALIDATION_FAILED: Reason must not exceed 500 characters | HTTP 400 - VALIDATION_FAILED | Pass |

_Result: 7 of 7 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingRequestsBlackBoxTest._

### 26.4 Table 16-3: Statement Coverage Test Cases (FR-16)

**Table 16-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-16-01 | confirm: permission, transition, notification, audit | PENDING booking 1 | returns CONFIRMED BOOKING_CONFIRMED | returns CONFIRMED BOOKING_CONFIRMED | Pass |
| SC-16-02 | reject: reason validated and stored, customer notified | reason ' League fixture ' | returns REJECTED League fixture BOOKING_REJECTED | returns REJECTED League fixture BOOKING_REJECTED | Pass |
| SC-16-03 | cancelByStaff: transition and notification statements | CONFIRMED booking, reason 'Storm' | returns CANCELLED Storm BOOKING_CANCELLED | returns CANCELLED Storm BOOKING_CANCELLED | Pass |
| SC-16-04 | complete: started confirmed booking completed and customer thanked | CONFIRMED booking that started 1 h ago | returns COMPLETED BOOKING_COMPLETED | returns COMPLETED BOOKING_COMPLETED | Pass |
| SC-16-05 | reschedule: validation, re-pricing and notification statements | move to 19:00 for 90 min | returns 2026-11-10T19:00 90 43.13 BOOKING_CHANGED | returns 2026-11-10T19:00 90 43.13 BOOKING_CHANGED | Pass |
| SC-16-06 | permissionService.require statement rejects staff without MANAGE_BOOKINGS | EMPLOYEE {VIEW_BOOKINGS} confirms | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| SC-16-07 | search + get statements | page 0 size 20, then get booking 1 | returns items=1 page=0 size=20 total=1 get=FP-261110-T0001 | returns items=1 page=0 size=20 total=1 get=FP-261110-T0001 | Pass |

_Result: 7 of 7 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingsWhiteBoxTest._

### 26.5 Table 16-4: Branch Coverage Test Cases (FR-16)

**Table 16-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-16-01 | canTransitionTo from PENDING: CONFIRMED/REJECTED/CANCELLED true, COMPLETED false | PENDING -> CONFIRMED, REJECTED, CANCELLED, COMPLETED | returns true,true,true,false | returns true,true,true,false | Pass |
| BC-16-02 | canTransitionTo from CONFIRMED: CANCELLED/COMPLETED true, REJECTED false | CONFIRMED -> CANCELLED, COMPLETED, REJECTED | returns true,true,false | returns true,true,false | Pass |
| BC-16-03 | canTransitionTo default branch: CANCELLED/COMPLETED/REJECTED are final | CANCELLED -> CONFIRMED, COMPLETED -> CANCELLED, REJECTED -> CONFIRMED | returns false,false,false | returns false,false,false | Pass |
| BC-16-04 | transition: !canTransitionTo -> INVALID_STATUS_TRANSITION | confirm a CANCELLED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-05 | validateReason(required): blank -> TRUE | reason '  ' | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| BC-16-06 | validateReason: length > 500 -> TRUE | reason 501 chars | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| BC-16-07 | complete: CONFIRMED && start after now -> TRUE | CONFIRMED booking tomorrow | throws 422 BOOKING_NOT_STARTED | throws 422 BOOKING_NOT_STARTED | Pass |
| BC-16-08 | complete: status != CONFIRMED -> guard FALSE, transition rejects PENDING | PENDING booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-09 | complete: start.isAfter(now) -> FALSE when start == now | CONFIRMED booking starting now | returns COMPLETED | returns COMPLETED | Pass |
| BC-16-10 | reschedule: status not open -> INVALID_STATUS_TRANSITION | COMPLETED booking | throws 409 INVALID_STATUS_TRANSITION | throws 409 INVALID_STATUS_TRANSITION | Pass |
| BC-16-11 | reschedule: req == null -> every input missing except pitch | req = null | throws 400 VALIDATION_FAILED [date, durationMinutes, startTime] | throws 400 VALIDATION_FAILED [date, durationMinutes, startTime] | Pass |
| BC-16-12 | reschedule: payment not PAID/REFUNDED -> amount re-priced | UNPAID 50.00, new duration 90 min | returns payment=37.50 | returns payment=37.50 | Pass |
| BC-16-13 | reschedule: payment PAID -> amount unchanged | PAID 25.00, new duration 120 min | returns payment=25.00 total=50.00 | returns payment=25.00 total=50.00 | Pass |
| BC-16-14 | reschedule: payment REFUNDED -> amount unchanged | REFUNDED 25.00 | returns payment=25.00 | returns payment=25.00 | Pass |
| BC-16-15 | reschedule: overlap only with itself is excluded | move 14:00 -> 14:30 (overlaps own slot) | returns 2026-11-10T14:30 | returns 2026-11-10T14:30 | Pass |
| BC-16-16 | search: size < 1 -> 1, size > 100 -> 100, page < 0 -> 0 | (page -1, size 0), (page 2, size 500) | returns 0/1\|2/100 | returns 0/1\|2/100 | Pass |
| BC-16-17 | find: booking id not found | booking 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-16-18 | cancelByStaff: paidNote for PAID booking | CONFIRMED + PAID, reason 'Storm' | returns true | returns true | Pass |

_Result: 18 of 18 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr16ManageBookingsWhiteBoxTest._

## 27. Requirement #17 — Working Hours and Schedules (FR-17)

### 27.1 Requirement #17 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-17 |
| **Requirement title** | Working Hours and Schedules |
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE / VIEW_SCHEDULE) |
| **Detailed description** | Staff maintain the facility working hours for each weekday (open or closed, opening and closing time) and view a day, week or month calendar of bookings and blocked periods, optionally filtered by pitch. |
| **Preconditions** | • The staff member is signed in with VIEW_SCHEDULE (calendar) or MANAGE_SCHEDULE (changes). |
| **Business rules** | • Times aligned to 30 minutes, closing after opening, open period at least 60 minutes; a day may appear only once.<br>• Calendar range: end not before start, at most 62 days.<br>• New hours apply to new bookings and to slot availability immediately. |
| **Implementation** | AdminController.workingHours/updateWorkingHours/schedule, ScheduleService |
| **Automated tests** | Fr17WorkingHoursBlackBoxTest, Fr17WorkingHoursWhiteBoxTest, CucumberSuite (FR-17-working-hours.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a staff member with schedule permissions I want to manage the facility opening hours and see the booking calendar So that customers can only book while the facility is open_

```gherkin
@FR-17
Feature: FR-17 Working hours and schedules
  As a staff member with schedule permissions
  I want to manage the facility opening hours and see the booking calendar
  So that customers can only book while the facility is open

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: The administrator views the weekly working hours
    When I send a GET request to "/api/admin/working-hours"
    Then the response status should be 200
    And the response should contain 7 items

  Scenario: New opening hours apply to new bookings
    Given I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "TUESDAY", "open": true, "openTime": "12:00", "closeTime": "20:00"}]
      """
    And the response status should be 200
    And I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-10" at "10:00" for 60 minutes
    Then the response status should be 422
    And the error code should be "OUTSIDE_OPERATING_HOURS"

  Scenario: Closing time before opening time is rejected
    When I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "MONDAY", "open": true, "openTime": "20:00", "closeTime": "08:00"}]
      """
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"

  Scenario: The weekly calendar shows bookings and maintenance periods
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes
    When I send a GET request to "/api/admin/schedule?from=2026-11-09&to=2026-11-15"
    Then the response status should be 200
    And the response should contain 2 items
    And an item should have "kind" equal to "BOOKING"
    And an item should have "kind" equal to "BLOCK"

  Scenario: A calendar range longer than 62 days is rejected
    When I send a GET request to "/api/admin/schedule?from=2026-11-01&to=2027-01-03"
    Then the response status should be 400
    And the field errors should include "to"

  Scenario: An employee without the manage-schedule permission cannot change the hours
    Given I am logged in as "receptionist Dana"
    When I send a PUT request to "/api/admin/working-hours" with:
      """
      [{"day": "MONDAY", "open": true, "openTime": "08:00", "closeTime": "22:00"}]
      """
    Then the response status should be 403
    And the error code should be "FORBIDDEN"
```

**Executed scenarios of FR-17-working-hours.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | The administrator views the weekly working hours | Scenario | 1 | Passed |
| 2 | New opening hours apply to new bookings | Scenario | 1 | Passed |
| 3 | Closing time before opening time is rejected | Scenario | 1 | Passed |
| 4 | The weekly calendar shows bookings and maintenance periods | Scenario | 1 | Passed |
| 5 | A calendar range longer than 62 days is rejected | Scenario | 1 | Passed |
| 6 | An employee without the manage-schedule permission cannot change the hours | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 27.2 Table 17-1: Equivalence Partition Test Cases (FR-17)

**Table 17-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-17-01 | Valid class: view working hours | GET /api/admin/working-hours | HTTP 200 - 7 item(s) | HTTP 200 - 7 days | Pass |
| EP-17-02 | Valid class: close the facility on Sundays | SUNDAY open=false | HTTP 200 - 7 item(s) | HTTP 200 - Sunday closed; availability for 2026-11-15 shows open=false | Pass |
| EP-17-03 | Invalid class: closing time before opening time | MONDAY 20:00-08:00 | HTTP 400 - VALIDATION_FAILED: Closing time must be after opening time | HTTP 400 - VALIDATION_FAILED (MONDAY) | Pass |
| EP-17-04 | Invalid class: time not on the hour or half hour | MONDAY 08:15-22:00 | HTTP 400 - VALIDATION_FAILED: Times must be on the hour or half hour | HTTP 400 - VALIDATION_FAILED (MONDAY) | Pass |
| EP-17-05 | Invalid class: same day listed twice | MONDAY twice | HTTP 400 - VALIDATION_FAILED: Day listed more than once | HTTP 400 - VALIDATION_FAILED (MONDAY) | Pass |
| EP-17-06 | Valid class: weekly calendar | from=2026-11-09, to=2026-11-15 | HTTP 200 - 2 item(s) | HTTP 200 - 1 booking event and 1 maintenance event | Pass |
| EP-17-07 | Invalid class: end date before start date | from=2026-11-15, to=2026-11-09 | HTTP 400 - VALIDATION_FAILED: The end date must not be before the start date | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| EP-17-08 | Invalid class: employee without MANAGE_SCHEDULE | reception@fpms.local updates hours | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-17-09 | Valid class: bookings follow the updated hours | TUESDAY 12:00-20:00; book 2026-11-10 10:00 | HTTP 422 - OUTSIDE_OPERATING_HOURS: The booking must be within operating hours (12:00 - 20:00) | HTTP 422 - OUTSIDE_OPERATING_HOURS | Pass |
| EP-17-10 | Valid class: monthly calendar filtered by pitch | from=2026-11-01, to=2026-11-30, pitch=Eagle Park | HTTP 200 - 1 item(s) | HTTP 200 - 1 event (maintenance) | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursBlackBoxTest._

### 27.3 Table 17-2: 2-BVA Test Cases (FR-17)

**Table 17-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-17-01 | Open period = 30 min (min 60 - 30) | MONDAY 08:00-08:30 | HTTP 400 - VALIDATION_FAILED: Open days must be open for at least 60 minutes | HTTP 400 - VALIDATION_FAILED | Pass |
| BVA-17-02 | Open period = 60 min (min) | MONDAY 08:00-09:00 | HTTP 200 - 7 item(s) | HTTP 200 - saved | Pass |
| BVA-17-03 | Schedule range = 62 days (max) | from=2026-11-01, to=2027-01-02 | HTTP 200 - 1 item(s) | HTTP 200 - events | Pass |
| BVA-17-04 | Schedule range = 63 days (max + 1) | from=2026-11-01, to=2027-01-03 | HTTP 400 - VALIDATION_FAILED: The range cannot exceed 62 days | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| BVA-17-05 | Widest day 00:00-23:30 (max aligned closing time) | MONDAY 00:00-23:30 | HTTP 200 - 7 item(s) | HTTP 200 - saved | Pass |
| BVA-17-06 | Schedule range = 0 days (from = to, daily view) | from=2026-11-12, to=2026-11-12 | HTTP 200 - 1 item(s) | HTTP 200 - events | Pass |

_Result: 6 of 6 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursBlackBoxTest._

### 27.4 Table 17-3: Statement Coverage Test Cases (FR-17)

**Table 17-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-17-01 | validateWorkingHours: loop completes without errors | Mon 08:00-23:00, Fri closed (08:00-23:00) | returns no errors | returns no errors | Pass |
| SC-17-02 | updateWorkingHours: existing row updated and saved, list returned | Monday -> 09:00-21:00 | returns MONDAY 09:00-21:00 open=true | returns MONDAY 09:00-21:00 open=true | Pass |
| SC-17-03 | updateWorkingHours: validation error statement | Monday 22:00-08:00 | throws 400 VALIDATION_FAILED [MONDAY] | throws 400 VALIDATION_FAILED [MONDAY] | Pass |
| SC-17-04 | events: bookings and blocks collected, sorted by start | Monday, all pitches | returns BLOCK:All pitches, BOOKING:Falcon Arena, BLOCK:Royal Stadium, BOOKING:Royal Stadium | returns BLOCK:All pitches, BOOKING:Falcon Arena, BLOCK:Royal Stadium, BOOKING:Royal Stadium | Pass |
| SC-17-05 | events: from/to null statement | from null | throws 400 VALIDATION_FAILED [from] | throws 400 VALIDATION_FAILED [from] | Pass |
| SC-17-06 | workingHours: mapping and sorting statements | rows Sunday, Monday | returns MONDAY,SUNDAY | returns MONDAY,SUNDAY | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursWhiteBoxTest._

### 27.5 Table 17-4: Branch Coverage Test Cases (FR-17)

**Table 17-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-17-01 | validateWorkingHours: request null / empty -> TRUE | null and [] | returns errors [days]\|errors [days] | returns errors [days]\|errors [days] | Pass |
| BC-17-02 | validateWorkingHours: day == null -> TRUE ('continue') | day null | returns errors [day] | returns errors [day] | Pass |
| BC-17-03 | validateWorkingHours: seen.add(day) -> FALSE | Monday twice | returns errors [MONDAY] | returns errors [MONDAY] | Pass |
| BC-17-04 | validateWorkingHours: open/close null -> TRUE | Tuesday close null | returns errors [TUESDAY] | returns errors [TUESDAY] | Pass |
| BC-17-05 | validateWorkingHours: !isAligned -> TRUE | Wednesday 08:10-23:00 | returns errors [WEDNESDAY] | returns errors [WEDNESDAY] | Pass |
| BC-17-06 | validateWorkingHours: close.isAfter(open) -> FALSE | Thursday 10:00-10:00 | returns errors [THURSDAY] | returns errors [THURSDAY] | Pass |
| BC-17-07 | validateWorkingHours: open < 60 min -> TRUE | Friday 10:00-10:30 | returns errors [FRIDAY] | returns errors [FRIDAY] | Pass |
| BC-17-08 | validateWorkingHours: open == 60 min -> FALSE | Saturday 10:00-11:00 | returns no errors | returns no errors | Pass |
| BC-17-09 | isAligned: seconds != 0 / nanos != 0 / minute 30 / minute 15 | 10:00:30, 10:00:00.5, 10:30, 10:15 | returns false,false,true,false | returns false,false,true,false | Pass |
| BC-17-10 | updateWorkingHours: row missing -> orElseGet creates a new WorkingHours | Sunday closed 10:00-20:00 | returns SUNDAY open=false | returns SUNDAY open=false | Pass |
| BC-17-11 | updateWorkingHours: employee lacking MANAGE_SCHEDULE | EMPLOYEE {VIEW_SCHEDULE} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-17-12 | events: to before from -> TRUE | from 11-09, to 11-08 | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-17-13 | events: range > 62 days -> TRUE | from 11-09, to + 63 days | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-17-14 | events: range == 62 days -> FALSE | from 11-09, to + 62 days | returns 0 item(s) | returns 0 item(s) | Pass |
| BC-17-15 | events: pitchId filter keeps matching bookings/blocks and facility-wide blocks | pitchId 1 (Falcon) | returns BLOCK:All pitches, BOOKING:Falcon Arena | returns BLOCK:All pitches, BOOKING:Falcon Arena | Pass |
| BC-17-16 | events: block with pitch null -> pitchId null, title = reason, status = type | facility-wide block | returns null Turf repair MAINTENANCE | returns null Turf repair MAINTENANCE | Pass |

_Result: 16 of 16 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr17WorkingHoursWhiteBoxTest._

## 28. Requirement #18 — Maintenance and Blocked Time (FR-18)

### 28.1 Requirement #18 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-18 |
| **Requirement title** | Maintenance and Blocked Time |
| **Actor(s)** | Administrator, Employee (MANAGE_SCHEDULE) |
| **Detailed description** | Staff block a pitch for MAINTENANCE or a private event (BLOCKED), or close the whole facility for a HOLIDAY. If the period overlaps active bookings the request is refused unless staff ask to cancel them, in which case the bookings are cancelled and the customers notified. Blocks can be listed and removed. |
| **Preconditions** | • The staff member is signed in with MANAGE_SCHEDULE. |
| **Business rules** | • Start and end aligned to 30 minutes, end after start and after now, length at most 31 days.<br>• MAINTENANCE and BLOCKED require a pitch; HOLIDAY applies to every pitch and cannot name one.<br>• Reason 3-300 characters. |
| **Implementation** | AdminController blocked-time endpoints, ScheduleService.createBlock/deleteBlock/blocks/validateBlock |
| **Automated tests** | Fr18BlockedTimeBlackBoxTest, Fr18BlockedTimeWhiteBoxTest, CucumberSuite (FR-18-blocked-time.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As a staff member with schedule permissions I want to block a pitch or the whole facility for maintenance, events or holidays So that no reservations are accepted while a pitch cannot be used_

```gherkin
@FR-18
Feature: FR-18 Maintenance and blocked time
  As a staff member with schedule permissions
  I want to block a pitch or the whole facility for maintenance, events or holidays
  So that no reservations are accepted while a pitch cannot be used

  Background:
    Given the facility has been reset with its demo data
    And I am logged in as "the administrator"

  Scenario: Staff block a free period for maintenance
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": false}
      """
    Then the response status should be 201
    And the response field "cancelledBookings" should contain 0 items
    Given I am logged in as "customer Ahmad"
    When I book "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: A block that overlaps an active booking is refused by default
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": false}
      """
    Then the response status should be 409
    And the error code should be "BLOCK_CONFLICTS_WITH_BOOKINGS"

  Scenario: Overlapping bookings are cancelled and the customer is notified on request
    Given "customer Ahmad" has booked "Falcon Arena" on "2026-11-11" at "10:00" for 60 minutes
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "MAINTENANCE", "start": "2026-11-11T09:00", "end": "2026-11-11T12:00",
       "reason": "Goal net repair", "cancelConflicting": true}
      """
    Then the response status should be 201
    And the response field "cancelledBookings.0" should be "{booking}"
    And "customer Ahmad" should have a notification of type "BOOKING_CANCELLED"

  Scenario: A facility-wide holiday blocks every pitch
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"type": "HOLIDAY", "start": "2026-11-18T00:00", "end": "2026-11-19T00:00", "reason": "National holiday"}
      """
    Then the response status should be 201
    Given I am logged in as "customer Ahmad"
    When I book "Royal Stadium" on "2026-11-18" at "10:00" for 60 minutes
    Then the response status should be 409
    And the error code should be "SLOT_BLOCKED"

  Scenario: A block that ends before it starts is rejected
    When I send a POST request to "/api/admin/blocked-times" with:
      """
      {"pitchId": {pitch:Falcon Arena}, "type": "BLOCKED", "start": "2026-11-11T12:00", "end": "2026-11-11T09:00",
       "reason": "Private event"}
      """
    Then the response status should be 400
    And the field errors should include "end"

  Scenario: Removing a maintenance period makes the slots bookable again
    Given I send a GET request to "/api/admin/blocked-times"
    And I remember the response field "0.id" as "maintenance"
    When I send a DELETE request to "/api/admin/blocked-times/{saved:maintenance}"
    Then the response status should be 204
    Given I am logged in as "customer Ahmad"
    When I book "Eagle Park" on "2026-11-12" at "10:00" for 60 minutes
    Then the response status should be 201
```

**Executed scenarios of FR-18-blocked-time.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | Staff block a free period for maintenance | Scenario | 1 | Passed |
| 2 | A block that overlaps an active booking is refused by default | Scenario | 1 | Passed |
| 3 | Overlapping bookings are cancelled and the customer is notified on request | Scenario | 1 | Passed |
| 4 | A facility-wide holiday blocks every pitch | Scenario | 1 | Passed |
| 5 | A block that ends before it starts is rejected | Scenario | 1 | Passed |
| 6 | Removing a maintenance period makes the slots bookable again | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 28.2 Table 18-1: Equivalence Partition Test Cases (FR-18)

**Table 18-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-18-01 | Valid class: maintenance on a free period | Falcon Arena 2026-11-11 09:00-12:00 | HTTP 201 | HTTP 201 - block created, no bookings cancelled | Pass |
| EP-18-02 | Invalid class: period overlaps an active booking (no cancel flag) | Falcon 2026-11-11 09:00-12:00, booking 10:00-11:00 | HTTP 409 - BLOCK_CONFLICTS_WITH_BOOKINGS: 1 active booking(s) overlap this period: FP-261111-T5Z2K. Choose another period or confirm cancelling them. | HTTP 409 - BLOCK_CONFLICTS_WITH_BOOKINGS | Pass |
| EP-18-03 | Valid class: overlapping booking cancelled on request | same period with cancelConflicting=true | HTTP 201 | HTTP 201 - booking cancelled and customer notified | Pass |
| EP-18-04 | Valid class: facility-wide holiday | HOLIDAY 2026-11-18 (all pitches) | HTTP 201 | HTTP 201 - holiday created; booking any pitch that day returns HTTP 409 SLOT_BLOCKED | Pass |
| EP-18-05 | Invalid class: holiday restricted to one pitch | HOLIDAY with pitchId | HTTP 400 - VALIDATION_FAILED: Holidays apply to the whole facility; leave the pitch empty | HTTP 400 - VALIDATION_FAILED (pitchId) | Pass |
| EP-18-06 | Invalid class: end before start | start 2026-11-11 12:00, end 09:00 | HTTP 400 - VALIDATION_FAILED: End must be after start | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| EP-18-07 | Valid class: remove a maintenance period | DELETE seeded Eagle Park maintenance (pitch 3) | HTTP 204 | HTTP 204 - removed; the slot can be booked (HTTP 201) | Pass |
| EP-18-08 | Invalid class: period entirely in the past | 2026-11-01 09:00-12:00 | HTTP 400 - VALIDATION_FAILED: The blocked period must end in the future | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| EP-18-09 | Invalid class: reason missing | reason=null | HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| EP-18-10 | Invalid class: employee without MANAGE_SCHEDULE | reception@fpms.local creates a block | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |

_Result: 10 of 10 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeBlackBoxTest._

### 28.3 Table 18-2: 2-BVA Test Cases (FR-18)

**Table 18-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-18-01 | Block length = 31 days (max) | 2026-11-20 00:00 to 2026-12-21 00:00 | HTTP 201 | HTTP 201 - created | Pass |
| BVA-18-02 | Block length = 31 days + 30 min (max + 30 min) | 2026-11-20 00:00 to 2026-12-21 00:30 | HTTP 400 - VALIDATION_FAILED: A single block cannot exceed 31 days | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| BVA-18-03 | Reason length = 2 (min - 1) | reason=ab | HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| BVA-18-04 | Reason length = 3 (min) | reason=abc | HTTP 201 | HTTP 201 - created | Pass |
| BVA-18-05 | Reason length = 300 (max) | reason=300 chars | HTTP 201 | HTTP 201 - created | Pass |
| BVA-18-06 | Reason length = 301 (max + 1) | reason=301 chars | HTTP 400 - VALIDATION_FAILED: Reason must be between 3 and 300 characters | HTTP 400 - VALIDATION_FAILED (reason) | Pass |
| BVA-18-07 | Block end = now (2026-11-09 08:00) | 2026-11-09 07:00-08:00 | HTTP 400 - VALIDATION_FAILED: The blocked period must end in the future | HTTP 400 - VALIDATION_FAILED (end) | Pass |
| BVA-18-08 | Block end = now + 30 min | 2026-11-09 07:00-08:30 | HTTP 201 | HTTP 201 - created | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeBlackBoxTest._

### 28.4 Table 18-3: Statement Coverage Test Cases (FR-18)

**Table 18-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-18-01 | createBlock: block saved, audit written, no cancellations | Eagle Park maintenance 09:00-13:00, 'Turf grooming' | returns Eagle Park MAINTENANCE Turf grooming cancelled=0 | returns Eagle Park MAINTENANCE Turf grooming cancelled=0 | Pass |
| SC-18-02 | createBlock: conflicts && !cancelConflicting statement | booking 10:00-11:00 inside block | throws 409 BLOCK_CONFLICTS_WITH_BOOKINGS | throws 409 BLOCK_CONFLICTS_WITH_BOOKINGS | Pass |
| SC-18-03 | createBlock: cancellation loop statements (status, reason, notification) | same clash, cancelConflicting = true | returns [FP-261110-T0021] CANCELLED Cancelled due to maintenance: Turf grooming notified=true | returns [FP-261110-T0021] CANCELLED Cancelled due to maintenance: Turf grooming notified=true | Pass |
| SC-18-04 | createBlock: validation error statement | reason 'ab' | throws 400 VALIDATION_FAILED [reason] | throws 400 VALIDATION_FAILED [reason] | Pass |
| SC-18-05 | deleteBlock: found, deleted and audited | block 5 | returns deleted | returns deleted | Pass |
| SC-18-06 | blocks: mapping statements incl. facility-wide name | 2 blocks (Eagle Park, facility-wide) | returns Eagle Park\|All pitches | returns Eagle Park\|All pitches | Pass |

_Result: 6 of 6 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeWhiteBoxTest._

### 28.5 Table 18-4: Branch Coverage Test Cases (FR-18)

**Table 18-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-18-01 | validateBlock: req == null -> TRUE | null | returns errors [request] | returns errors [request] | Pass |
| BC-18-02 | validateBlock: type null; reason null -> '' (length 0) | type null, reason null | returns errors [reason, type] | returns errors [reason, type] | Pass |
| BC-18-03 | validateBlock: reason > 300 -> TRUE | reason 301 chars | returns errors [reason] | returns errors [reason] | Pass |
| BC-18-04 | validateBlock: reason 3 and 300 chars -> FALSE | 'abc' and 300 chars | returns no errors\|no errors | returns no errors\|no errors | Pass |
| BC-18-05 | validateBlock: start or end null -> TRUE (early return) | end null | returns errors [start] | returns errors [start] | Pass |
| BC-18-06 | validateBlock: end not after start -> TRUE | 13:00-09:00 | returns errors [end] | returns errors [end] | Pass |
| BC-18-07 | validateBlock: end not after now -> TRUE | yesterday 09:00 - today 08:00 (now) | returns errors [end] | returns errors [end] | Pass |
| BC-18-08 | validateBlock: duration > 31 days -> TRUE | 31 days + 30 min | returns errors [end] | returns errors [end] | Pass |
| BC-18-09 | validateBlock: duration == 31 days -> FALSE | 31 days | returns no errors | returns no errors | Pass |
| BC-18-10 | validateBlock: HOLIDAY && pitchId != null -> TRUE | HOLIDAY for pitch 3 | returns errors [pitchId] | returns errors [pitchId] | Pass |
| BC-18-11 | createBlock: pitchId == null -> every pitch checked, block pitch null | HOLIDAY whole facility | returns All pitches HOLIDAY checked=2 | returns All pitches HOLIDAY checked=2 | Pass |
| BC-18-12 | createBlock: pitch not found -> NOT_FOUND | pitch 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-18-13 | createBlock: employee without MANAGE_SCHEDULE | EMPLOYEE {VIEW_SCHEDULE} | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-18-14 | deleteBlock: block not found | block 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-18-15 | blocks: from/to null -> today-7 .. from+60 | from null, to null | returns 2026-11-02T00:00 2027-01-02T00:00 | returns 2026-11-02T00:00 2027-01-02T00:00 | Pass |

_Result: 15 of 15 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr18BlockedTimeWhiteBoxTest._

## 29. Requirement #19 — Payments (FR-19)

### 29.1 Requirement #19 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-19 |
| **Requirement title** | Payments |
| **Actor(s)** | Customer, Administrator, Employee (CONFIRM_PAYMENTS) |
| **Detailed description** | No online payment is used. Every booking starts with an UNPAID payment for cash at the facility. A customer may report a manual bank transfer (status PENDING_VERIFICATION). Only staff can confirm a payment as PAID (cash or verified transfer) and record a refund for a paid booking that was cancelled or rejected. |
| **Preconditions** | • A booking with its payment record exists. |
| **Business rules** | • Transfer note 4-300 characters; only an UNPAID payment can be reported.<br>• Confirmation only for PENDING, CONFIRMED or COMPLETED bookings and not twice (HTTP 409 ALREADY_PAID).<br>• Refund only for PAID payments of CANCELLED or REJECTED bookings.<br>• Customers can never mark a payment as paid (HTTP 403). |
| **Implementation** | CustomerController.reportPayment, AdminController payment endpoints, PaymentService |
| **Automated tests** | Fr19PaymentsBlackBoxTest, Fr19PaymentsWhiteBoxTest, CucumberSuite (FR-19-payments.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As the facility I want payments to be settled in cash at the desk or by a transfer that staff verify manually So that no online payment is needed and every payment is confirmed by a person_

```gherkin
@FR-19
Feature: FR-19 Payments (cash at the facility or manual confirmation)
  As the facility
  I want payments to be settled in cash at the desk or by a transfer that staff verify manually
  So that no online payment is needed and every payment is confirmed by a person

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has booked "Falcon Arena" on "2026-11-12" at "18:00" for 60 minutes

  Scenario: A staff member records a cash payment
    Given I am logged in as "employee Rami"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "Paid at desk"}
      """
    Then the response status should be 200
    And the response field "status" should be "PAID"
    And the response field "confirmedBy" should be "Rami Khalil"

  Scenario: A payment cannot be confirmed twice
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "Paid at desk"}
      """
    Then the response status should be 409
    And the error code should be "ALREADY_PAID"

  Scenario: The customer reports a bank transfer for verification
    Given I am logged in as "customer Ahmad"
    When I send a POST request to "/api/bookings/{booking}/payment" with:
      """
      {"note": "TRX-778812"}
      """
    Then the response status should be 200
    And the response field "status" should be "PENDING_VERIFICATION"
    And the response field "method" should be "MANUAL_TRANSFER"

  Scenario: A customer cannot mark a payment as paid
    Given I am logged in as "customer Ahmad"
    When I send a POST request to "/api/admin/payments/{paymentId}/confirm" with:
      """
      {"method": "CASH_AT_FACILITY", "note": "I paid"}
      """
    Then the response status should be 403
    And the error code should be "FORBIDDEN"

  Scenario: A paid booking that staff cancel can be refunded
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    And I send a POST request to "/api/admin/bookings/{bookingId}/cancel" with:
      """
      {"reason": "Pitch flooded"}
      """
    When I send a POST request to "/api/admin/payments/{paymentId}/refund" with:
      """
      {"reason": "Cash returned"}
      """
    Then the response status should be 200
    And the response field "status" should be "REFUNDED"

  Scenario: A payment of an active booking cannot be refunded
    Given the administrator has recorded a cash payment for that booking
    And I am logged in as "the administrator"
    When I send a POST request to "/api/admin/payments/{paymentId}/refund"
    Then the response status should be 422
    And the error code should be "BOOKING_STILL_ACTIVE"
```

**Executed scenarios of FR-19-payments.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | A staff member records a cash payment | Scenario | 1 | Passed |
| 2 | A payment cannot be confirmed twice | Scenario | 1 | Passed |
| 3 | The customer reports a bank transfer for verification | Scenario | 1 | Passed |
| 4 | A customer cannot mark a payment as paid | Scenario | 1 | Passed |
| 5 | A paid booking that staff cancel can be refunded | Scenario | 1 | Passed |
| 6 | A payment of an active booking cannot be refunded | Scenario | 1 | Passed |

_6 of 6 scenario definitions passed (6 executions including outline examples)._

### 29.2 Table 19-1: Equivalence Partition Test Cases (FR-19)

**Table 19-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-19-01 | Valid class: new booking | Create booking | HTTP 201 - reference=FP-261112-ZXMGM, status=PENDING, totalPrice=28.75 | HTTP 201 - payment UNPAID, method CASH_AT_FACILITY | Pass |
| EP-19-02 | Valid class: staff with CONFIRM_PAYMENTS confirms cash | staff@fpms.local confirms | HTTP 200 - status=PAID | HTTP 200 - status PAID, confirmedBy Rami Khalil | Pass |
| EP-19-03 | Invalid class: payment already confirmed | confirm the same payment twice | HTTP 409 - ALREADY_PAID: This payment has already been confirmed | HTTP 409 - ALREADY_PAID | Pass |
| EP-19-04 | Valid class: customer reports a bank transfer | note=TRX-778812 | HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - status PENDING_VERIFICATION, method MANUAL_TRANSFER | Pass |
| EP-19-05 | Invalid class: customer tries to mark a payment as paid | customer calls admin confirm | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-19-06 | Invalid class: booking cancelled | confirm payment of a cancelled booking | HTTP 422 - BOOKING_NOT_PAYABLE: Payments cannot be confirmed for cancelled or rejected bookings | HTTP 422 - BOOKING_NOT_PAYABLE | Pass |
| EP-19-07 | Valid class: refund a paid payment of a cancelled booking | paid, then cancelled by staff, refund | HTTP 200 - status=REFUNDED | HTTP 200 - status REFUNDED | Pass |
| EP-19-08 | Invalid class: refund while booking still active | paid, booking PENDING | HTTP 422 - BOOKING_STILL_ACTIVE: Refunds are only recorded for cancelled or rejected bookings | HTTP 422 - BOOKING_STILL_ACTIVE | Pass |
| EP-19-09 | Invalid class: refund an unpaid payment | UNPAID payment | HTTP 409 - PAYMENT_NOT_PAID: Only paid payments can be refunded | HTTP 409 - PAYMENT_NOT_PAID | Pass |
| EP-19-10 | Valid class: list payments awaiting verification | status=PENDING_VERIFICATION | HTTP 200 - 1 item(s) | HTTP 200 - 1 payment | Pass |
| EP-19-11 | Invalid class: transfer already reported | report the same booking twice | HTTP 409 - PAYMENT_NOT_UNPAID: Only unpaid bookings can be reported as paid | HTTP 409 - PAYMENT_NOT_UNPAID | Pass |

_Result: 11 of 11 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsBlackBoxTest._

### 29.3 Table 19-2: 2-BVA Test Cases (FR-19)

**Table 19-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-19-01 | Transfer note length = 3 (min 4 - 1) | note=TRX | HTTP 400 - VALIDATION_FAILED: Please provide the transfer reference (at least 4 characters) | HTTP 400 - VALIDATION_FAILED (note) | Pass |
| BVA-19-02 | Transfer note length = 4 (min) | note=TRX1 | HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - PENDING_VERIFICATION | Pass |
| BVA-19-03 | Transfer note length = 300 (max) | note=300 chars | HTTP 200 - status=PENDING_VERIFICATION | HTTP 200 - PENDING_VERIFICATION | Pass |
| BVA-19-04 | Transfer note length = 301 (max + 1) | note=301 chars | HTTP 400 - VALIDATION_FAILED: Note must not exceed 300 characters | HTTP 400 - VALIDATION_FAILED (note) | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsBlackBoxTest._

### 29.4 Table 19-3: Statement Coverage Test Cases (FR-19)

**Table 19-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-19-01 | confirm: PAID, method, paidAt, confirmedBy, note, notification, audit | UNPAID cash payment, method CASH_AT_FACILITY, note ' Paid at desk ' | returns PAID CASH_AT_FACILITY 2026-11-09T08:00 User 1 Paid at desk | returns PAID CASH_AT_FACILITY 2026-11-09T08:00 User 1 Paid at desk | Pass |
| SC-19-02 | submitManualPayment: PENDING_VERIFICATION + MANUAL_TRANSFER + note | own booking, note ' TRX-12345 ' | returns PENDING_VERIFICATION MANUAL_TRANSFER TRX-12345 | returns PENDING_VERIFICATION MANUAL_TRANSFER TRX-12345 | Pass |
| SC-19-03 | refund: REFUNDED status, note and notification | PAID payment of a cancelled booking | returns REFUNDED Weather refund | returns REFUNDED Weather refund | Pass |
| SC-19-04 | list: repository query mapped to DTOs | status UNPAID | returns 1 item(s) | returns 1 item(s) | Pass |

_Result: 4 of 4 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsWhiteBoxTest._

### 29.5 Table 19-4: Branch Coverage Test Cases (FR-19)

**Table 19-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-19-01 | confirm: status == PAID -> TRUE | PAID payment | throws 409 ALREADY_PAID | throws 409 ALREADY_PAID | Pass |
| BC-19-02 | confirm: status == REFUNDED -> TRUE | REFUNDED payment | throws 409 PAYMENT_REFUNDED | throws 409 PAYMENT_REFUNDED | Pass |
| BC-19-03 | confirm: booking CANCELLED -> TRUE | cancelled booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-04 | confirm: booking REJECTED -> TRUE | rejected booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-05 | confirm: method == null keeps method; note blank keeps note | PENDING_VERIFICATION transfer, method null, note '  ' | returns PAID MANUAL_TRANSFER TRX-555 | returns PAID MANUAL_TRANSFER TRX-555 | Pass |
| BC-19-06 | validateNote: note > 300 -> TRUE | note 301 chars | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-07 | find: payment not found | payment 99 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-08 | confirm: staff user not found | actor id 2 not in repository | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-09 | confirm: require(CONFIRM_PAYMENTS) fails for a customer | CUSTOMER principal | throws 403 FORBIDDEN | throws 403 FORBIDDEN | Pass |
| BC-19-10 | submitManualPayment: note == null -> TRUE | note null | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-11 | submitManualPayment: trimmed note < 4 -> TRUE | note ' abc ' | throws 400 VALIDATION_FAILED [note] | throws 400 VALIDATION_FAILED [note] | Pass |
| BC-19-12 | submitManualPayment: owner filter -> empty -> NOT_FOUND | booking of customer 5 | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-13 | submitManualPayment: reference == null -> '' -> NOT_FOUND | reference null | throws 404 NOT_FOUND | throws 404 NOT_FOUND | Pass |
| BC-19-14 | submitManualPayment: payment == null -> TRUE | booking without payment record | throws 409 PAYMENT_NOT_UNPAID | throws 409 PAYMENT_NOT_UNPAID | Pass |
| BC-19-15 | submitManualPayment: status != UNPAID -> TRUE | PENDING_VERIFICATION payment | throws 409 PAYMENT_NOT_UNPAID | throws 409 PAYMENT_NOT_UNPAID | Pass |
| BC-19-16 | submitManualPayment: booking not open -> TRUE | COMPLETED booking | throws 422 BOOKING_NOT_PAYABLE | throws 422 BOOKING_NOT_PAYABLE | Pass |
| BC-19-17 | submitManualPayment: reference trimmed and upper-cased | ' fp-261110-t0001 ' | returns PENDING_VERIFICATION | returns PENDING_VERIFICATION | Pass |
| BC-19-18 | refund: status != PAID -> TRUE | UNPAID payment | throws 409 PAYMENT_NOT_PAID | throws 409 PAYMENT_NOT_PAID | Pass |
| BC-19-19 | refund: booking neither CANCELLED nor REJECTED -> TRUE | PAID, booking CONFIRMED | throws 422 BOOKING_STILL_ACTIVE | throws 422 BOOKING_STILL_ACTIVE | Pass |
| BC-19-20 | refund: REJECTED booking allowed; note blank -> default text | PAID, booking REJECTED, note null | returns REFUNDED Refunded at facility | returns REFUNDED Refunded at facility | Pass |

_Result: 20 of 20 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr19PaymentsWhiteBoxTest._

## 30. Requirement #20 — Reports (FR-20)

### 30.1 Requirement #20 — Full BDD Description

| Field | Value |
|---|---|
| **Requirement ID** | FR-20 |
| **Requirement title** | Reports |
| **Actor(s)** | Administrator, Employee (VIEW_REPORTS) |
| **Detailed description** | Management reports for a chosen period: totals (bookings, effective bookings, completed, cancelled, rejected, cancellation rate, revenue from paid payments, booked hours, new and active customers), a daily, weekly or monthly trend, top pitches, utilisation per pitch (booked hours versus available hours) and customer activity, plus a CSV export of the bookings. |
| **Preconditions** | • The staff member is signed in with VIEW_REPORTS. |
| **Business rules** | • Both dates are required; end not before start; at most 366 days.<br>• Revenue counts only PAID payments; refunded payments count as 0.<br>• CSV values are escaped and protected against spreadsheet formula injection. |
| **Implementation** | AdminController.report/exportCsv, ReportService |
| **Automated tests** | Fr20ReportsBlackBoxTest, Fr20ReportsWhiteBoxTest, CucumberSuite (FR-20-reports.feature) |

#### Gherkin scenarios (Given / When / Then / And)

_User story: As the facility manager I want booking, revenue, utilisation and customer activity reports for a chosen period So that I can measure how the facility performs_

```gherkin
@FR-20
Feature: FR-20 Reports
  As the facility manager
  I want booking, revenue, utilisation and customer activity reports for a chosen period
  So that I can measure how the facility performs

  Background:
    Given the facility has been reset with its demo data
    And "customer Ahmad" has a COMPLETED booking at "Falcon Arena" starting "2026-11-02T18:00" for 60 minutes with payment PAID
    And "customer Lina" has a COMPLETED booking at "Royal Stadium" starting "2026-11-03T18:00" for 120 minutes with payment PAID
    And "customer Ahmad" has a CANCELLED booking at "Falcon Arena" starting "2026-11-04T18:00" for 60 minutes with payment UNPAID
    And "customer Lina" has a CONFIRMED booking at "Eagle Park" starting "2026-11-05T18:00" for 60 minutes with payment UNPAID

  Scenario: The manager views a daily report for one week
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-07&granularity=DAILY"
    Then the response status should be 200
    And the response field "totals.totalBookings" should be "4"
    And the response field "totals.cancelled" should be "1"
    And the response field "totals.revenue" should be "100.00"
    And the response field "trend" should contain 7 items
    And the response field "utilization" should contain 6 items

  Scenario: The report can be grouped by month
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-10-01&to=2026-11-30&granularity=MONTHLY"
    Then the response status should be 200
    And the response field "trend" should contain 2 items
    And the response field "trend.1.period" should be "2026-11"

  Scenario: A period whose end is before its start is rejected
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-11-07&to=2026-11-01"
    Then the response status should be 400
    And the field errors should include "to"

  Scenario: A period longer than 366 days is rejected
    Given I am logged in as "the administrator"
    When I send a GET request to "/api/admin/reports?from=2026-01-01&to=2027-01-02&granularity=MONTHLY"
    Then the response status should be 400
    And the error code should be "VALIDATION_FAILED"

  Scenario: An employee without the view-reports permission cannot see reports
    Given I am logged in as "employee Rami"
    When I send a GET request to "/api/admin/reports?from=2026-11-01&to=2026-11-07"
    Then the response status should be 403
    And the error code should be "FORBIDDEN"
```

**Executed scenarios of FR-20-reports.feature (Cucumber)**

| # | Scenario | Type | Executions | Result |
|---|---|---|---|---|
| 1 | The manager views a daily report for one week | Scenario | 1 | Passed |
| 2 | The report can be grouped by month | Scenario | 1 | Passed |
| 3 | A period whose end is before its start is rejected | Scenario | 1 | Passed |
| 4 | A period longer than 366 days is rejected | Scenario | 1 | Passed |
| 5 | An employee without the view-reports permission cannot see reports | Scenario | 1 | Passed |

_5 of 5 scenario definitions passed (5 executions including outline examples)._

### 30.2 Table 20-1: Equivalence Partition Test Cases (FR-20)

**Table 20-1: Equivalence Partition Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| EP-20-01 | Valid class: daily report for a week with data | from=2026-11-01, to=2026-11-07, DAILY | HTTP 200 | HTTP 200 - 4 bookings, 1 cancelled, revenue 100.00, 7 daily rows | Pass |
| EP-20-02 | Valid class: weekly grouping | from=2026-11-01, to=2026-11-14, WEEKLY | HTTP 200 | HTTP 200 - 3 weekly rows starting 'Week of' | Pass |
| EP-20-03 | Valid class: monthly grouping | from=2026-10-01, to=2026-11-30, MONTHLY | HTTP 200 | HTTP 200 - 2 rows (2026-10, 2026-11) | Pass |
| EP-20-04 | Invalid class: end date before start date | from=2026-11-07, to=2026-11-01 | HTTP 400 - VALIDATION_FAILED: The end date must not be before the start date | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| EP-20-05 | Invalid class: required dates missing | no from/to | HTTP 400 - MALFORMED_REQUEST: The request is malformed or contains values in an invalid format | HTTP 400 - MALFORMED_REQUEST | Pass |
| EP-20-06 | Invalid class: employee without VIEW_REPORTS | staff@fpms.local | HTTP 403 - FORBIDDEN: You do not have permission to perform this action | HTTP 403 - FORBIDDEN | Pass |
| EP-20-07 | Valid class: CSV export | GET /api/admin/reports/export.csv for 2026-11-01..07 | HTTP 200 - text/csv;charset=UTF-8, 5 lines (header + 4 bookings) | HTTP 200 - text/csv with header + 4 rows | Pass |
| EP-20-08 | Valid class: most booked pitch and utilisation | from=2026-11-01, to=2026-11-07 | HTTP 200 | HTTP 200 - utilisation for 6 pitches; top pitch has the most occupying bookings | Pass |

_Result: 8 of 8 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsBlackBoxTest._

### 30.3 Table 20-2: 2-BVA Test Cases (FR-20)

**Table 20-2: 2-BVA Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BVA-20-01 | Range = 366 days (max) | from=2026-01-01, to=2027-01-01 | HTTP 200 | HTTP 200 - report | Pass |
| BVA-20-02 | Range = 367 days (max + 1) | from=2026-01-01, to=2027-01-02 | HTTP 400 - VALIDATION_FAILED: The report range cannot exceed 366 days | HTTP 400 - VALIDATION_FAILED (to) | Pass |
| BVA-20-03 | Range = 1 day (min, from = to) | from=2026-11-02, to=2026-11-02 | HTTP 200 | HTTP 200 - 1 booking, 1 daily row | Pass |
| BVA-20-04 | Range with 0 bookings (minimum data) | from=2026-10-01, to=2026-10-01 | HTTP 200 | HTTP 200 - totals 0, cancellation rate 0.0 | Pass |

_Result: 4 of 4 black-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsBlackBoxTest._

### 30.4 Table 20-3: Statement Coverage Test Cases (FR-20)

**Table 20-3: Statement Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| SC-20-01 | build: every aggregation statement (totals, revenue, hours, customers) | 4 bookings: completed+paid, cancelled, rejected, confirmed+unpaid | returns total=4 effective=2 completed=1 cancelled=1 rejected=1 rate=25.0 revenue=50.00 hours=2.0 new=3 active=2 | returns total=4 effective=2 completed=1 cancelled=1 rejected=1 rate=25.0 revenue=50.00 hours=2.0 new=3 active=2 | Pass |
| SC-20-02 | build: trend, top pitches, utilisation and customer tables | same 4 bookings, 105 h available per pitch | returns trend=7 top=Falcon Arena(2) util=Falcon Arena 1.9% customers=Ahmad Nasser,Lina Mansour | returns trend=7 top=Falcon Arena(2) util=Falcon Arena 1.9% customers=Ahmad Nasser,Lina Mansour | Pass |
| SC-20-03 | generate: data loaded, available hours from operating windows, build called | 2026-11-02..2026-11-08, granularity null | returns DAILY JOD available=105.0 new=1 | returns DAILY JOD available=105.0 new=1 | Pass |
| SC-20-04 | exportCsv: header and one row per booking | 2 bookings (one with payment, one without) | returns lines=3 row1=FP-261110-T0001,Falcon Arena,Ahmad Nasser,user4@example.com,2026-11-02T18:00,2026-11-02T19:00,60,COMPLETED,50.00,PAID | returns lines=3 row1=FP-261110-T0001,Falcon Arena,Ahmad Nasser,user4@example.com,2026-11-02T18:00,2026-11-02T19:00,60,COMPLETED,50.00,PAID | Pass |
| SC-20-05 | validateRange: missing date statement | from null | throws 400 VALIDATION_FAILED [from] | throws 400 VALIDATION_FAILED [from] | Pass |

_Result: 5 of 5 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsWhiteBoxTest._

### 30.5 Table 20-4: Branch Coverage Test Cases (FR-20)

**Table 20-4: Branch Coverage Test Cases**

| Test Case ID | Input Condition | Input | Actual Output | Expected Output | Pass/Fail |
|---|---|---|---|---|---|
| BC-20-01 | validateRange: to before from -> TRUE | 11-08..11-02 | throws 400 VALIDATION_FAILED [to] | throws 400 VALIDATION_FAILED [to] | Pass |
| BC-20-02 | validateRange: 366 days -> FALSE, 367 days -> TRUE | 2026-01-01..2027-01-01 / ..2027-01-02 | returns valid\|throws 400 VALIDATION_FAILED [to] | returns valid\|throws 400 VALIDATION_FAILED [to] | Pass |
| BC-20-03 | periodKey: DAILY / WEEKLY / MONTHLY switch branches | Thursday 2026-11-05 | returns 2026-11-05\|Week of 2026-11-02\|2026-11 | returns 2026-11-05\|Week of 2026-11-02\|2026-11 | Pass |
| BC-20-04 | paidAmount: payment null / not PAID / PAID | no payment, UNPAID, PAID 50.00 | returns 0\|0\|50.00 | returns 0\|0\|50.00 | Pass |
| BC-20-05 | utilizationPercent: available <= 0 -> 0; booked > available -> capped 100 | (5, 0), (12, 10), (3, 12) | returns 0.0\|100.0\|25.0 | returns 0.0\|100.0\|25.0 | Pass |
| BC-20-06 | percent: total == 0 -> 0.0; otherwise rounded to 1 dp | (0, 0), (1, 3) | returns 0.0\|33.3 | returns 0.0\|33.3 | Pass |
| BC-20-07 | csv: null / formula prefix / comma / quote / newline / plain | null, '=SUM(A1)', 'Smith, J', 'say "hi"', 'a\nb', 'Plain' | returns \|'=SUM(A1)\|"Smith, J"\|"say ""hi"""\|"a\nb"\|Plain | returns \|'=SUM(A1)\|"Smith, J"\|"say ""hi"""\|"a\nb"\|Plain | Pass |
| BC-20-08 | build: no bookings -> zero totals, rate 0.0, utilisation 0.0 | no bookings | returns total=0 rate=0.0 util=0.0 customers=0 | returns total=0 rate=0.0 util=0.0 customers=0 | Pass |
| BC-20-09 | build: period key not pre-filled and pitch not in list -> computeIfAbsent creates them | PENDING booking on 2026-10-30 at a pitch missing from the list | returns trend=8 pitches=3 first=2026-10-30 | returns trend=8 pitches=3 first=2026-10-30 | Pass |
| BC-20-10 | build: last booking updated only when a later start is seen | bookings 11-07 then 11-05 | returns 2026-11-07T09:00 | returns 2026-11-07T09:00 | Pass |
| BC-20-11 | build: more than 10 customers -> list trimmed to 10 | 11 customers, one booking each | returns 10 item(s) | returns 10 item(s) | Pass |
| BC-20-12 | build: MONTHLY granularity groups the week into one period | 4 bookings, MONTHLY | returns 2026-11 total=4 confirmed=1 completed=1 cancelled=1 rejected=1 revenue=50.00 | returns 2026-11 total=4 confirmed=1 completed=1 cancelled=1 rejected=1 revenue=50.00 | Pass |

_Result: 12 of 12 white-box test case(s) passed, 0 failed, 0 not run. Actual outputs were captured automatically during the test run; test classes: Fr20ReportsWhiteBoxTest._

## 31. Actual Test Results

### 31.1 Results by test suite

**JUnit results reported by Maven Surefire**

| Suite | Classes | Tests | Passed | Failed | Skipped | Time (s) |
|---|---|---|---|---|---|---|
| BDD acceptance (Cucumber) | 1 | 118 | 118 | 0 | 0 | 47.3 |
| Black-box API (EP, 2-BVA) | 20 | 316 | 316 | 0 | 0 | 92.0 |
| White-box unit (statement, branch) | 20 | 436 | 436 | 0 | 0 | 23.1 |
| End-to-end journeys (HTTP) | 1 | 2 | 2 | 0 | 0 | 7.5 |
| Supporting tests | 3 | 28 | 28 | 0 | 0 | 17.5 |
| Total | 45 | 900 | 900 | 0 | 0 | 187.4 |

### 31.2 Results by requirement

**Passed / designed test cases per requirement**

| ID | Requirement | BDD | EP | 2-BVA | Statement | Branch | Result |
|---|---|---|---|---|---|---|---|
| FR-01 | User Registration | 6/6 | 8/8 | 12/12 | 6/6 | 24/24 | Pass |
| FR-02 | Login and Logout | 5/5 | 8/8 | 4/4 | 8/8 | 19/19 | Pass |
| FR-03 | Manage Customer Profile | 6/6 | 8/8 | 10/10 | 6/6 | 17/17 | Pass |
| FR-04 | Browse Available Pitches | 5/5 | 6/6 | 4/4 | 4/4 | 7/7 | Pass |
| FR-05 | Search and Filter Pitches | 6/6 | 10/10 | 8/8 | 9/9 | 14/14 | Pass |
| FR-06 | View Pitch Details | 4/4 | 6/6 | 4/4 | 4/4 | 6/6 | Pass |
| FR-07 | View Available Time Slots | 5/5 | 6/6 | 5/5 | 5/5 | 10/10 | Pass |
| FR-08 | Create a Reservation | 8/8 | 11/11 | 10/10 | 6/6 | 22/22 | Pass |
| FR-09 | Calculate Booking Price | 4/4 | 9/9 | 10/10 | 8/8 | 29/29 | Pass |
| FR-10 | Prevent Overlapping Reservations | 6/6 | 9/9 | 6/6 | 4/4 | 8/8 | Pass |
| FR-11 | View Booking History | 4/4 | 8/8 | 4/4 | 3/3 | 10/10 | Pass |
| FR-12 | Cancel a Booking | 6/6 | 8/8 | 5/5 | 4/4 | 10/10 | Pass |
| FR-13 | Notifications | 5/5 | 9/9 | 8/8 | 6/6 | 10/10 | Pass |
| FR-14 | Administrator Login and Role-Based Access Control | 6/6 | 11/11 | 5/5 | 8/8 | 20/20 | Pass |
| FR-15 | Manage Pitches | 6/6 | 12/12 | 12/12 | 9/9 | 31/31 | Pass |
| FR-16 | Manage Booking Requests | 6/6 | 12/12 | 7/7 | 7/7 | 18/18 | Pass |
| FR-17 | Working Hours and Schedules | 6/6 | 10/10 | 6/6 | 6/6 | 16/16 | Pass |
| FR-18 | Maintenance and Blocked Time | 6/6 | 10/10 | 8/8 | 6/6 | 15/15 | Pass |
| FR-19 | Payments | 6/6 | 11/11 | 4/4 | 4/4 | 20/20 | Pass |
| FR-20 | Reports | 5/5 | 8/8 | 4/4 | 5/5 | 12/12 | Pass |

In total 316 black-box cases (180 EP, 136 2-BVA) and 436 white-box cases (118 statement, 318 branch) were designed; 752 passed, 0 failed and 0 were not run.

### 31.3 Defects found and fixed

**Defects found by testing, review and browser checks**

| ID | Defect | Found by | Cause and fix | Status |
|---|---|---|---|---|
| DEF-01 | Pitch search with a requested time slot returned HTTP 500 | Black-box test EP-05-09 (search with date, start time, duration and onlyAvailable=true) | PitchService.isRequestedSlotFree called the transactional BookingService.quote; a business exception thrown inside that call marked the surrounding read transaction as rollback-only, so committing the search failed even though the exception had been handled. Fix: BookingService.quote is declared with noRollbackFor = ApiException.class, so an expected business rejection no longer poisons the caller's transaction. Regression tests: EP-05-09 and EP-10-09 (quote for an occupied slot). | Fixed and verified |
| DEF-02 | Dashboard did not show bookings per status | Requirement review of the administration dashboard | The dashboard returned totals, today's and upcoming bookings but no counts for pending, confirmed, completed, cancelled and rejected bookings, and no count of payments awaiting verification. Fix: DashboardDto and DashboardService return the per-status counts and the PENDING_VERIFICATION payment count from the database; the admin page shows them. Regression test: DemoDataSeederIntegrationTest compares every figure with the database rows. | Fixed and verified |
| DEF-03 | Home page showed hard-coded opening hours | Manual browser check of the home page | index.html contained the fixed text '08:00-23:00, open 7 days a week', which did not match the configured working hours (for example a later opening on Friday). Fix: GET /api/public/info returns the working hours and the home page computes the displayed range and number of open days from them. Regression test: BookingEngineEdgeCaseTest checks that a closed day appears in the public information. | Fixed and verified |
| DEF-04 | Horizontal overflow at tablet and laptop widths | Manual browser check (home page 16 px wider than the viewport at about 780 px; admin schedule, hours and audit-log tables clipped or scrolling at 1280 px) | A two-column grid nested inside another two-column grid could not shrink its feature cards below the width of their longest word; the admin week grid used 140 px minimum columns and the admin pages placed wide tables side by side. Fix: The nested grid collapses to one column below 1000 px and feature text may wrap; week-grid columns may shrink to 110 px; side-by-side admin panels stack below 1500 px. | Fixed and verified |

### 31.4 Additional verification on PostgreSQL

**Manual verification against the production database**

| Check | Procedure | Observed result |
|---|---|---|
| Concurrent double-booking attempt on PostgreSQL 18.6 | 8 simultaneous POST /api/bookings requests for the same pitch and slot against the running application backed by PostgreSQL. | 1 request returned HTTP 201 and 7 returned HTTP 409; exactly one booking row was stored. |
| End-to-end customer and administrator flows in the browser | Registration, login, browsing, slot selection, booking, cancellation, staff confirmation, payment confirmation, blocked time and reports exercised through the HTML/JavaScript frontend on http://localhost:8080. | All flows completed successfully against PostgreSQL. |
| Persistence across an application restart (PostgreSQL 18.6) | A booking was created through the customer portal, the application was stopped and started again, and the booking was looked up again through the portal and the API. | Booking FP-261125-7XPF9 was still present after the restart with the same pitch, time, status (PENDING), price (40.00 JOD), payment status (UNPAID) and notes; it was then cancelled and remains stored as CANCELLED. |
| Dashboard figures against the live database | The administration dashboard of the running application was compared with the per-status totals returned by the booking search API and with the payment list of the payments API. | All figures matched: 323 bookings = 30 pending + 62 confirmed + 184 completed + 38 cancelled + 9 rejected (same totals from the booking search per status); 6 payments awaiting verification; paid revenue 15,200.13 JOD equal to the sum of the PAID amounts among the 323 payment records. |

### 31.5 End-to-end and supporting tests

**Tests outside the per-requirement tables**

| Test class | Tests | Failed | Purpose |
|---|---|---|---|
| UserJourneyEndToEndTest | 2 | 0 | Complete customer journey (register, login, browse, filter, details, availability, quote, book, history, notifications, cancel, logout) and administrator journey (dashboard, create and edit pitch, confirm and reject, cash payment, maintenance block and schedule, report revenue, CSV export, role-based access) over real HTTP against the running application. |
| BookingEngineEdgeCaseTest | 13 | 0 | Booking engine edge cases: same start and end, same start with shorter or longer duration, inside, partial overlap at start and end, enclosing, adjacent before and after, cancellation restoring availability, staff rescheduling into an occupied slot, concurrent overlapping requests, and a day the facility is closed (including the public opening hours). |
| DemoDataSeederIntegrationTest | 4 | 0 | Seeds a month of demonstration bookings and verifies unique references, valid durations, consistent payments, no overlapping active bookings, no bookings during maintenance, that every dashboard figure (status counts, payments awaiting verification, paid revenue) equals the database rows, and that reports, customer details and CSV export work on realistic data. |
| SettingsServiceTest | 11 | 0 | Booking policy settings: reading the policy with defaults, read-only and unknown keys, numeric ranges at both boundaries, duration alignment and ordering, boolean and text values, auditing. |

## 32. JaCoCo Coverage Results

### 32.1 Overall coverage

**Overall JaCoCo coverage (all automated tests)**

| Counter | Covered | Missed | Total | Coverage |
|---|---|---|---|---|
| Instruction | 13,357 | 334 | 13,691 | 97.6% |
| Branch | 1,140 | 88 | 1,228 | 92.8% |
| Line | 2,223 | 46 | 2,269 | 98.0% |
| Complexity | 994 | 122 | 1,116 | 89.1% |
| Method | 464 | 34 | 498 | 93.2% |

### 32.2 Threshold verification

**Coverage thresholds enforced by mvn verify**

| Metric | Required | Achieved | Status |
|---|---|---|---|
| Line coverage | >= 80% | 98.0% | Met |
| Branch coverage | >= 75% | 92.8% | Met |

### 32.3 Coverage by package

**Line and branch coverage per package**

| Package | Classes | Lines | Line % | Branches | Branch % |
|---|---|---|---|---|---|
| com.fpms.config | 10 | 288/292 | 98.6% | 92/104 | 88.5% |
| com.fpms.domain | 17 | 125/125 | 100.0% | 31/35 | 88.6% |
| com.fpms.dto | 51 | 50/51 | 98.0% | 0/0 | n/a |
| com.fpms.exception | 3 | 24/38 | 63.2% | 1/2 | 50.0% |
| com.fpms.security | 5 | 103/103 | 100.0% | 56/58 | 96.6% |
| com.fpms.service | 23 | 1529/1541 | 99.2% | 943/1001 | 94.2% |
| com.fpms.web | 4 | 104/119 | 87.4% | 17/28 | 60.7% |

| Package | Line % | Branch % |
|---|---|---|
| config | 98.6 | 88.5 |
| domain | 100.0 | 88.6 |
| dto | 98.0 | 0.0 |
| exception | 63.2 | 50.0 |
| security | 100.0 | 96.6 |
| service | 99.2 | 94.2 |
| web | 87.4 | 60.7 |

_Figure 24: Line and branch coverage per package_

_The full interactive report (per class, per method, with highlighted source lines) is produced at target/site/jacoco/index.html by the same build. The figures above are copied from target/site/jacoco/jacoco.csv of the reported run._

## 33. Limitations

- The system models a single facility with one currency (JOD by default, configurable in the settings).
- Online payment is intentionally not supported: payments are made in cash at the facility or by manual transfer confirmed by staff.
- Notifications are in-app only; no e-mail or SMS gateway is integrated.
- Revoked token ids are kept in memory: after a server restart a token that was logged out stays usable until it expires, and a multi-instance deployment would need a shared revocation store.
- Automated tests run on H2 in PostgreSQL mode; the PostgreSQL-only exclusion constraint and persistence across restarts were verified manually against PostgreSQL rather than in the automated suite.
- End-to-end tests drive the application over HTTP; the HTML/JavaScript pages were checked manually in a browser, and there are no automated browser (Selenium/Playwright) tests.
- No load or performance testing was carried out.
- Uploaded images are stored on the local file system of the server.
- The Flyway version used logs a warning that PostgreSQL 18 is newer than the versions it was tested with; migrations validate and run correctly.

## 34. Conclusion

The Football Pitch Management System addresses the problems stated at the beginning of this report: customers see live availability and prices and book online, staff manage bookings, schedules, payments and pitches in a permission-controlled administration portal, and management sees figures calculated from the recorded data. All twenty functional requirements were implemented and specified with executable BDD scenarios. The final build executed 900 automated tests: 900 passed, 0 failed and 0 were skipped, with a line coverage of 98.0% and branch coverage of 92.8%, above the required 80% and 75%. The most critical business rule, preventing double bookings, is protected by a pessimistic row lock, an overlap query and a PostgreSQL exclusion constraint, and was verified by automated edge-case and concurrency tests and manually on PostgreSQL.

The limitations in the previous chapter mark the natural next steps: an online payment provider, e-mail or SMS notifications, a shared token revocation store and automated browser tests.

## Appendix A — Reproducing the Results

All results in this report can be reproduced from the source code with the scripts in the scripts folder (Windows):

**Commands**

| Command | Effect |
|---|---|
| scripts\run-tests.bat | Runs every automated test (mvnw clean test). |
| scripts\generate-coverage.bat | Runs mvnw clean verify: all tests, JaCoCo report and threshold check. |
| scripts\generate-pdf.bat | Regenerates this report (PDF, DOCX, Markdown) and the generated documentation from the latest results. |
| scripts\run-app.bat | Starts the application on http://localhost:8080 (PostgreSQL). |

**Result files**

| File | Content |
|---|---|
| target/site/jacoco/index.html | JaCoCo HTML coverage report |
| target/surefire-reports/ | JUnit XML and text reports |
| target/cucumber-reports/cucumber.html, cucumber.json | Cucumber BDD reports |
| target/test-evidence/evidence.jsonl | Recorded EP, 2-BVA, statement and branch test cases |
| docs/submission/results/ | Snapshot of the results used for this report |
