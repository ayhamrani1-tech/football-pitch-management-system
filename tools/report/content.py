"""Builds the academic report content from the real results, the requirement catalogue and the report config."""
from __future__ import annotations

import json
from pathlib import Path

from model import Bullets, Code, Cover, Figure, Heading, KeyValue, Orientation, PageBreak, Para, Table, Toc
from results import KINDS, ROOT, Results, pct, result_label

HERE = Path(__file__).resolve().parent
TEST_TABLE_WIDTHS = [2.3, 5.6, 5.0, 6.1, 6.0, 1.7]
SCREENSHOTS = ROOT / "docs" / "submission" / "screenshots"
LINE_THRESHOLD, BRANCH_THRESHOLD = 80.0, 75.0

# ERD layout: table -> (column, row, main columns). Columns and keys mirror db/migration/common/V1__initial_schema.sql.
ERD_ENTITIES = {
    "customer_profiles": (0, 0, ["PK,FK user_id", "city", "date_of_birth", "preferred_position"]),
    "users": (1, 0, ["PK id", "email (unique)", "password_hash", "full_name", "role", "enabled", "locked_until"]),
    "user_permissions": (2, 0, ["PK,FK user_id", "PK permission"]),
    "notifications": (0, 1, ["PK id", "FK user_id", "type", "title", "is_read", "booking_reference"]),
    "bookings": (1, 1, ["PK id", "reference (unique)", "FK customer_id", "FK pitch_id", "start_time", "end_time",
                        "total_price", "status"]),
    "payments": (2, 1, ["PK id", "FK booking_id (unique)", "amount", "method", "status", "FK confirmed_by"]),
    "pitch_images": (0, 2, ["PK id", "FK pitch_id", "url", "caption", "sort_order"]),
    "pitches": (1, 2, ["PK id", "name (unique)", "pitch_size", "surface", "capacity", "hourly_price", "active"]),
    "pitch_facilities": (2, 2, ["PK,FK pitch_id", "PK facility"]),
    "pricing_rules": (0, 3, ["PK id", "FK pitch_id (null = all)", "rule_type", "days_of_week", "percent_change"]),
    "blocked_times": (1, 3, ["PK id", "FK pitch_id (null = all)", "block_type", "start_time", "end_time", "FK created_by"]),
    "(no foreign keys)": (2, 3, ["working_hours", "audit_logs", "system_settings"]),
}
# (from, to, cardinality at "from", cardinality at "to", meaning)
ERD_RELATIONS = [
    ("users", "customer_profiles", "1", "0..1", "has profile"),
    ("users", "user_permissions", "1", "0..*", "is granted"),
    ("users", "bookings", "1", "0..*", "books (customer_id)"),
    ("users", "notifications", "1", "0..*", "receives"),
    ("users", "payments", "0..1", "0..*", "confirms (confirmed_by)"),
    ("bookings", "payments", "1", "1", "is paid by"),
    ("pitches", "bookings", "1", "0..*", "is reserved by"),
    ("pitches", "pitch_images", "1", "0..*", "shows"),
    ("pitches", "pitch_facilities", "1", "0..*", "offers"),
    ("pitches", "pricing_rules", "0..1", "0..*", "is priced by"),
    ("pitches", "blocked_times", "0..1", "0..*", "is blocked by"),
]

TECHNIQUE = {
    "EP": ("Equivalence Partition Test Cases", "black-box"),
    "BVA": ("2-BVA Test Cases", "black-box"),
    "STATEMENT": ("Statement Coverage Test Cases", "white-box"),
    "BRANCH": ("Branch Coverage Test Cases", "white-box"),
}


def load_catalogue() -> list[dict]:
    return json.loads((HERE / "requirements.json").read_text(encoding="utf-8"))


def load_config() -> dict:
    return json.loads((ROOT / "docs" / "submission" / "report-config.json").read_text(encoding="utf-8"))


def fmt_pct(covered: int, total: int) -> str:
    return f"{pct(covered, total):.1f}%"


def clean(text) -> str:
    return str(text if text is not None else "-").replace("\r", "").replace("\n", "\\n")


# ---------------------------------------------------------------------- per-requirement blocks

def requirement_tables(res: Results, number: int, req: dict) -> list:
    fr = req["id"]
    blocks = []
    for idx, kind in enumerate(KINDS, start=1):
        title, family = TECHNIQUE[kind]
        rows = res.rows(fr, kind)
        caption = f"Table {number}-{idx}: {title}"
        blocks.append(Heading(2, f"{caption} ({fr})"))
        passed = sum(1 for r in rows if result_label(r) == "Pass")
        failed = sum(1 for r in rows if result_label(r) == "Fail")
        not_run = sum(1 for r in rows if result_label(r) == "Not Run")
        headers = ["Test Case ID", "Input Condition", "Input", "Actual Output", "Expected Output", "Pass/Fail"]
        body = [[r["id"], clean(r["condition"]), clean(r["input"]), clean(r["actual"]), clean(r["expected"]),
                 result_label(r)] for r in rows]
        widths, result_col = TEST_TABLE_WIDTHS, 5
        if not body:
            body = [[f"{fr}-{kind}", "No test case recorded", "-", "Not Run", "-", "Not Run"]]
            not_run = 1
        note = (f"Result: {passed} of {len(rows)} {family} test case(s) passed, {failed} failed, {not_run} not run. "
                f"Actual outputs were captured automatically during the test run; test classes: "
                f"{', '.join(sorted({r['test'].split('.')[0] for r in rows if r.get('test') not in (None, '-')})) or '-'}.")
        blocks.append(Table(caption=caption, headers=headers, rows=body, widths=widths, result_col=result_col, note=note))
    return blocks


def requirement_section(res: Results, number: int, req: dict) -> list:
    fr = req["id"]
    feature = res.features.get(fr)
    blocks = [Orientation(landscape=False),
              Heading(1, f"Requirement #{number} \u2014 {req['title']} ({fr})"),
              Heading(2, f"Requirement #{number} \u2014 Full BDD Description")]
    tests = sorted({r["test"].split(".")[0] for k in KINDS for r in res.rows(fr, k) if r.get("test") not in (None, "-")})
    kv = [("Requirement ID", fr), ("Requirement title", req["title"]), ("Actor(s)", req["actor"]),
          ("Detailed description", req["description"]), ("Preconditions", req["preconditions"]),
          ("Business rules", req["rules"]), ("Implementation", ", ".join(req["implementation"])),
          ("Automated tests", ", ".join(tests + (["CucumberSuite (" + feature.path.name + ")"] if feature else [])) or "-")]
    blocks.append(KeyValue(kv))
    blocks.append(Heading(3, "Gherkin scenarios (Given / When / Then / And)"))
    if feature:
        if feature.narrative:
            blocks.append(Para("User story: " + " ".join(feature.narrative), "note"))
        blocks.append(Code(feature.text.strip()))
        rows = [[str(i), s.name, s.keyword, str(s.executions), s.result] for i, s in enumerate(feature.scenarios, start=1)]
        passed = sum(1 for s in feature.scenarios if s.result == "Passed")
        blocks.append(Table(caption=f"Executed scenarios of {feature.path.name} (Cucumber)",
                            headers=["#", "Scenario", "Type", "Executions", "Result"], rows=rows,
                            widths=[0.8, 9.6, 2.6, 1.8, 1.8], result_col=4,
                            note=f"{passed} of {len(feature.scenarios)} scenario definitions passed "
                                 f"({sum(s.executions for s in feature.scenarios)} executions including outline examples)."))
    else:
        blocks.append(Para("No feature file found for this requirement - Not Run.", "note"))
    blocks.append(Orientation(landscape=True))
    blocks.extend(requirement_tables(res, number, req))
    return blocks


# ---------------------------------------------------------------------- front matter chapters

def intro(res: Results, cat: list, cfg: dict) -> list:
    return [
        Orientation(landscape=False),
        Heading(1, "Introduction"),
        Heading(2, "Purpose of this report"),
        Para("This report documents the Football Pitch Management System developed for the Software Engineering course: "
             "its requirements, architecture, database, implementation and the evidence that it works. For each of the "
             "twenty functional requirements it gives a full behaviour-driven (BDD) description with executable Gherkin "
             "scenarios, followed by four test design tables: equivalence partitioning (EP), two-value boundary value "
             "analysis (2-BVA), statement coverage and branch coverage. Every Actual Output and every Pass/Fail value was "
             "produced by the automated test run described in the Testing Methodology chapter, and every screenshot was "
             "taken from the running application; nothing was entered by hand."),
        Heading(2, "Scope of the system"),
        Para("The system is a complete web application for a football facility with two portals. The **customer portal** "
             "supports registration, login, profile management, browsing and searching pitches, viewing pitch details and "
             "free time slots, price quotes, reservations with a unique reference, cancellation, booking history and "
             "notifications. The **administration portal** supports a dashboard, pitch management with images, booking "
             "request handling, working hours and calendar, maintenance and blocked time, customers, employees with roles "
             "and permissions, pricing rules, payments and reports. Payments are made **in cash at the facility** or by a "
             "manual bank transfer that staff confirm; there is no online payment."),
        Heading(2, "Structure of the report"),
        Para("The report first states the problem, the objectives and the functional and non-functional requirements, then "
             "describes the architecture, the database (with its entity-relationship diagram), the most important "
             "implementation decisions and screenshots of the working application. The testing part explains the "
             "methodology and then presents, requirement by requirement, the BDD description followed by the EP, 2-BVA, "
             "statement and branch coverage tables. It ends with the actual results of the test run, the JaCoCo coverage, "
             "the limitations and the conclusion."),
        Heading(2, "Conventions"),
        Bullets([
            "Tables are numbered per requirement: Table N-1 (EP), N-2 (2-BVA), N-3 (statement coverage) and N-4 (branch coverage) for Requirement #N.",
            "Test case identifiers follow the pattern EP-NN-xx, BVA-NN-xx, SC-NN-xx and BC-NN-xx where NN is the requirement number.",
            "A test case **passes** when the actual output equals the expected output (HTTP status, error code and any additional assertion for black-box cases; the exact returned value or thrown error for white-box cases).",
            "A test case that was not executed is shown as **Not Run**. In the reported run every designed test case was executed.",
            "All dates are relative to the fixed test clock: Monday 9 November 2026, 08:00 (local facility time).",
        ]),
    ]


def problem_statement() -> list:
    return [
        Heading(1, "Problem Statement"),
        Para("Small and medium football facilities typically take reservations by telephone, messaging apps and a paper or "
             "spreadsheet calendar. This causes recurring problems:"),
        Bullets([
            "**Double bookings:** two staff members (or a staff member and a walk-in customer) promise the same pitch for overlapping times, because nobody sees the other's reservation in time.",
            "**No self-service:** customers cannot see which slots are free or what a slot costs; they have to call during opening hours and wait for an answer.",
            "**Inconsistent prices:** weekend, evening and promotional prices are applied from memory, so customers are charged differently for the same slot.",
            "**Lost money and disputes:** cash and bank transfers are not linked to a reservation, so it is unclear which bookings were paid, refunded or still owed.",
            "**No overview for management:** owners cannot see utilisation, revenue per pitch or cancellation rates without manual counting.",
            "**Unclear responsibilities:** every employee can change everything, and there is no record of who confirmed, rejected or moved a booking.",
        ]),
        Para("The facility therefore needs a web system that makes availability visible to customers in real time, prevents "
             "overlapping reservations even under concurrent requests, calculates prices consistently, links every payment to "
             "its booking, gives staff a controlled administration portal with role-based permissions and an audit trail, and "
             "produces reports from the recorded data."),
    ]


def objectives(res: Results) -> list:
    return [
        Heading(1, "Objectives"),
        Heading(2, "Project objectives"),
        Bullets([
            "Provide a customer portal for registration, login, browsing and filtering pitches, viewing live availability and prices, booking, cancelling and following the booking history.",
            "Provide an administration portal with a dashboard calculated from the database, pitch, booking, schedule, blocked-time, customer, employee, pricing, payment, settings and report management.",
            "Guarantee that no two active reservations of the same pitch overlap, including when requests arrive at the same moment.",
            "Calculate prices per 30-minute segment from the base rate and the active pricing rules, and show the same price in the quote, the booking and the payment.",
            "Support only the payment methods that really exist (cash at the facility and manual bank transfer) with explicit payment statuses.",
            "Enforce authentication and role/permission checks on the server for every protected operation.",
            "Store all data persistently in PostgreSQL with a versioned schema.",
        ]),
        Heading(2, "Quality and testing objectives"),
        Bullets([
            "Specify every functional requirement with executable BDD scenarios (Given / When / Then).",
            "Design black-box test cases with equivalence partitioning and 2-value boundary value analysis, and white-box test cases for statement and branch coverage, for all twenty requirements.",
            f"Reach at least {LINE_THRESHOLD:.0f}% line coverage and {BRANCH_THRESHOLD:.0f}% branch coverage measured by JaCoCo, enforced by the build.",
            "Verify complete customer and administrator journeys end to end over real HTTP, and the booking engine's edge cases (overlaps, adjacency, closed days, maintenance, concurrency).",
            "Report only results that were actually produced by an executed test run.",
        ]),
    ]


def functional_requirements(res: Results, cat: list) -> list:
    rows = []
    for r in cat:
        f = res.features.get(r["id"])
        rows.append([r["id"], r["title"], r["actor"],
                     str(res.count(r["id"], "EP") + res.count(r["id"], "BVA")),
                     str(res.count(r["id"], "STATEMENT") + res.count(r["id"], "BRANCH")),
                     str(len(f.scenarios)) if f else "0"])
    return [
        Heading(1, "Functional Requirements"),
        Para("The twenty functional requirements below were derived from the problem statement. Requirements FR-01 to "
             "FR-13 belong to the customer portal and FR-14 to FR-20 to the administration portal. The full BDD description "
             "of every requirement (actors, preconditions, business rules, Gherkin scenarios) is given in the requirement "
             "chapters of the testing part."),
        Table(caption="Functional requirements and number of designed test cases",
              headers=["ID", "Requirement", "Actor(s)", "Black-box cases", "White-box cases", "BDD scenarios"],
              rows=rows, widths=[1.3, 4.4, 5.0, 1.9, 1.9, 1.9]),
        Table(caption="Short description of each functional requirement", headers=["ID", "Description"],
              rows=[[r["id"], r["description"]] for r in cat], widths=[1.3, 15.3]),
    ]


def non_functional(res: Results) -> list:
    return [
        Heading(1, "Non-Functional Requirements"),
        Para("The non-functional requirements and the way each one was verified are listed below. Where a property was "
             "not measured, the table says so instead of claiming a result."),
        Table(caption="Non-functional requirements", headers=["ID", "Category", "Requirement", "How it is met and verified"],
              widths=[1.4, 2.4, 6.0, 6.8], rows=[
            ["NFR-01", "Security", "Passwords are stored as BCrypt hashes; protected endpoints require a valid JWT; every administration operation checks role and permission on the server.",
             "SecurityConfig, @PreAuthorize permission checks. Verified by the FR-02 and FR-14..FR-20 black-box tests (401 without token, 403 with insufficient role) and the RBAC steps of UserJourneyEndToEndTest."],
            ["NFR-02", "Security", "Accounts are locked for 15 minutes after five consecutive failed logins; logout revokes the token.",
             "AuthService, TokenRevocationService. Verified by the FR-02 BVA cases (4 vs 5 failures) and the logout step of the end-to-end customer journey."],
            ["NFR-03", "Integrity", "Two active bookings of the same pitch never overlap, also under concurrent requests.",
             "Pessimistic row lock, overlap query and PostgreSQL exclusion constraint. Verified by BookingEngineEdgeCaseTest (overlap matrix, 6 concurrent threads), the FR-10 concurrency test and a manual concurrency test on PostgreSQL."],
            ["NFR-04", "Reliability", "All data is stored persistently and survives an application restart.",
             "PostgreSQL 18 with Flyway-versioned schema. Verified manually: a booking created through the UI was still present with the same status, price and notes after restarting the application."],
            ["NFR-05", "Usability", "Pages are usable on desktop and mobile widths; errors are shown as readable messages, not stack traces.",
             "Responsive CSS (breakpoints at 1000 px and 720 px) and a uniform JSON error body. Checked in the browser (no horizontal overflow at the tested widths); not measured with users."],
            ["NFR-06", "Maintainability", "Layered architecture, business rules only in services, typed DTOs, schema migrations.",
             "Package structure in the Architecture chapter; enforced coverage thresholds keep the code under test."],
            ["NFR-07", "Testability", f"Line coverage >= {LINE_THRESHOLD:.0f}% and branch coverage >= {BRANCH_THRESHOLD:.0f}%.",
             "JaCoCo check in mvn verify fails the build below the thresholds; see the JaCoCo chapter for the measured values."],
            ["NFR-08", "Portability", "Runs on Windows with Java 21 and PostgreSQL; no platform-specific code.",
             "Windows .bat scripts plus the Maven wrapper; tests run on H2 in PostgreSQL mode."],
            ["NFR-09", "Performance", "Interactive pages respond without noticeable delay for a single facility.",
             "Not measured: no load or performance test was executed. The full automated suite runs in minutes on a laptop."],
            ["NFR-10", "Auditability", "Staff actions on bookings, payments, pitches, users and settings are recorded.",
             "AuditService writes audit_logs rows; visible in the administration portal (Audit log)."],
        ]),
    ]


def architecture(res: Results) -> list:
    return [
        Heading(1, "System Overview and Architecture"),
        Heading(2, "Technology stack"),
        Table(caption="Technology stack", headers=["Layer", "Technology", "Purpose"], widths=[3.2, 5.6, 7.8], rows=[
            ["Language / runtime", "Java 21 (Eclipse Temurin)", "Backend implementation"],
            ["Framework", "Spring Boot 3.5.7 (Web, Security, Data JPA, Validation)", "REST API, dependency injection, transactions"],
            ["Security", "Spring Security, JWT (jjwt 0.12.6, HS256), BCrypt", "Stateless authentication, password hashing, RBAC"],
            ["Persistence", "Hibernate / JPA, Flyway migrations", "Object-relational mapping, versioned schema"],
            ["Database", "PostgreSQL 18 (production), H2 2.x in PostgreSQL mode (tests)", "Relational storage"],
            ["Frontend", "HTML5, CSS3, vanilla JavaScript (fetch API)", "Customer portal and administration portal"],
            ["Build", "Apache Maven (wrapper mvnw)", "Build, dependency management, test execution"],
            ["Testing", "JUnit 5, Mockito, Spring MockMvc, Cucumber 7.20 (Gherkin)", "Unit, API and BDD tests"],
            ["Coverage", "JaCoCo 0.8.12", "Line and branch coverage with enforced thresholds"],
            ["Version control", "Git, GitHub (private repository)", "Source control and submission"],
        ]),
        Heading(2, "Layered architecture"),
        Para("The backend follows a classic layered architecture. Browser pages call the REST API with JSON. A security filter "
             "authenticates the JWT on every request before the controllers run. Controllers only translate HTTP to service "
             "calls; all business rules live in the service layer, which runs inside database transactions and uses Spring "
             "Data repositories for persistence. Errors are raised as typed business exceptions and converted to a uniform "
             "JSON error body (HTTP status, error code, message and field errors) by a global exception handler."),
        Figure(kind="architecture", caption="Layered architecture of the Football Pitch Management System"),
        Heading(2, "Package structure"),
        Table(caption="Backend packages (com.fpms)", headers=["Package", "Responsibility", "Main classes"], widths=[2.4, 6.0, 8.2], rows=[
            ["web", "REST controllers (public, auth, customer, admin)", "PublicController, AuthController, CustomerController, AdminController"],
            ["service", "Business rules, validation, pricing, availability, reports", "BookingService, PricingService, AvailabilityService, PitchService, ScheduleService, PaymentService, ReportService, AuthService, ProfileService, NotificationService, UserAdminService, SettingsService"],
            ["security", "JWT issuing and validation, permissions, logout revocation", "JwtService, JwtAuthenticationFilter, PermissionService, TokenRevocationService, AppUserPrincipal"],
            ["domain", "JPA entities and enumerations", "User, Pitch, Booking, Payment, PricingRule, BlockedTime, WorkingHours, Notification, AuditLog, SystemSetting"],
            ["repository", "Spring Data JPA repositories with custom queries and row locks", "BookingRepository, PitchRepository, PaymentRepository, ..."],
            ["dto", "Request and response records", "AuthDtos, BookingDtos, PitchDtos, AdminDtos, ReportDtos"],
            ["config", "Security, web, clock, properties and demo data", "SecurityConfig, CoreConfig, WebConfig, AppProperties, DemoDataSeeder"],
            ["exception", "Business exception and global error mapping", "ApiException, GlobalExceptionHandler"],
        ]),
        Heading(2, "Security design"),
        Bullets([
            "Passwords are stored only as BCrypt hashes; the plain password is never logged or returned.",
            "Login returns a signed JWT (HS256) with the user id, role and a unique token id (jti); tokens expire after a configurable lifetime (480 minutes by default, 60 minutes in the test profile).",
            "Logout stores the token id in a revocation list until the token would have expired; revoked tokens are rejected.",
            "Five consecutive failed logins lock the account for 15 minutes; deactivated users cannot log in and their existing tokens stop working.",
            "Role-based access control: CUSTOMER, EMPLOYEE and ADMIN roles plus seven fine-grained staff permissions checked on every administration endpoint.",
            "Uploaded images are validated by size and by their binary signature (PNG, JPEG, WEBP), stored under generated names, and served read-only.",
            "CSV exports neutralise spreadsheet formulas; all responses use a uniform error format that never exposes stack traces.",
            "Secrets (database password, JWT secret) are read from environment variables or a git-ignored local configuration file.",
        ]),
        Heading(2, "Main REST endpoints"),
        Table(caption="Representative REST API endpoints", headers=["Method and path", "Purpose", "Access"], widths=[6.4, 6.6, 3.6], rows=[
            ["POST /api/auth/register", "Create a customer account (FR-01)", "Public"],
            ["POST /api/auth/login, /logout; GET /me", "Sign in, sign out, current user (FR-02)", "Public / signed in"],
            ["GET, PUT /api/profile; PUT /api/profile/password", "View and update profile, change password (FR-03)", "Signed in"],
            ["GET /api/pitches?q,size,surface,minPrice,maxPrice,date,startTime,duration", "Browse, search and filter pitches (FR-04, FR-05)", "Public"],
            ["GET /api/pitches/{id}", "Pitch details (FR-06)", "Public"],
            ["GET /api/pitches/{id}/availability?date", "Time slots for a day (FR-07)", "Public"],
            ["GET /api/pitches/{id}/quote", "Price quote (FR-09)", "Public"],
            ["POST /api/bookings; GET /api/bookings/my", "Create a reservation, booking history (FR-08, FR-11)", "Customer"],
            ["POST /api/bookings/{ref}/cancel, /payment", "Cancel, report a transfer (FR-12, FR-19)", "Customer"],
            ["GET /api/notifications; POST .../read-all", "Notifications (FR-13)", "Signed in"],
            ["GET /api/admin/dashboard", "Statistics (FR-14)", "Staff"],
            ["/api/admin/pitches[/{id}[/status|/images]]", "Manage pitches and images (FR-15)", "Admin"],
            ["/api/admin/bookings[/{id}/confirm|reject|cancel|complete|reschedule]", "Manage booking requests (FR-16)", "VIEW/MANAGE_BOOKINGS"],
            ["/api/admin/working-hours, /api/admin/schedule", "Working hours, calendar (FR-17)", "VIEW/MANAGE_SCHEDULE"],
            ["/api/admin/blocked-times", "Maintenance and blocked time (FR-18)", "MANAGE_SCHEDULE"],
            ["/api/admin/payments[/{id}/confirm|refund]", "Payments (FR-19)", "CONFIRM_PAYMENTS"],
            ["GET /api/admin/reports, /reports/export.csv", "Reports and CSV export (FR-20)", "VIEW_REPORTS"],
            ["/api/admin/customers, /employees, /pricing-rules, /settings, /announcements, /audit-logs", "Customers, staff, pricing, policy, announcements, audit", "Admin / VIEW_CUSTOMERS"],
        ]),
    ]


def database() -> list:
    return [
        Heading(1, "Database Design"),
        Heading(2, "Overview"),
        Para("The production database is PostgreSQL. The schema is created and versioned by Flyway migrations "
             "(V1 initial schema, V2 reference data, V3 vendor-specific protection). The same portable schema runs on H2 in "
             "PostgreSQL compatibility mode for the automated tests. All monetary values use NUMERIC(10,2); all time values "
             "are stored as local facility time."),
        Heading(2, "Tables"),
        Table(caption="Database tables", headers=["Table", "Purpose", "Key columns", "Integrity constraints"],
              widths=[3.0, 4.2, 5.0, 4.4], rows=[
            ["users", "All accounts (customers, employees, administrators)", "id, email, password_hash, full_name, phone, role, enabled, failed_login_attempts, locked_until", "PK id; UNIQUE email; CHECK role"],
            ["customer_profiles", "Optional customer details", "user_id, city, date_of_birth, preferred_position", "PK/FK user_id (cascade)"],
            ["user_permissions", "Staff permissions", "user_id, permission", "PK (user_id, permission); FK users"],
            ["pitches", "Pitches offered by the facility", "id, name, description, location, pitch_size, surface, capacity, hourly_price, open_time, close_time, active", "UNIQUE name; CHECK price >= 0, close > open, capacity > 0"],
            ["pitch_facilities", "Facilities of a pitch", "pitch_id, facility", "PK (pitch_id, facility); FK pitches"],
            ["pitch_images", "Image gallery", "id, pitch_id, url, caption, sort_order", "FK pitches (cascade)"],
            ["bookings", "Reservations", "id, reference, customer_id, pitch_id, start_time, end_time, duration_minutes, total_price, status, version", "UNIQUE reference; FK users, pitches; CHECK end > start, price >= 0, status; EXCLUDE overlap (PostgreSQL)"],
            ["payments", "One payment record per booking", "id, booking_id, amount, method, status, paid_at, confirmed_by, note", "UNIQUE booking_id; CHECK method, status, amount >= 0"],
            ["pricing_rules", "Weekend, peak-hour and promotion rules", "id, name, rule_type, pitch_id, days_of_week, start_time, end_time, valid_from, valid_to, percent_change, active", "CHECK type; CHECK percent between -90 and 200"],
            ["working_hours", "Facility opening hours per weekday", "day_of_week, is_open, open_time, close_time", "UNIQUE day_of_week; CHECK close > open"],
            ["blocked_times", "Maintenance, blocked periods, holidays", "id, pitch_id (null = whole facility), block_type, start_time, end_time, reason", "CHECK type; CHECK end > start"],
            ["notifications", "In-app notifications", "id, user_id, type, title, message, is_read, booking_reference", "FK users (cascade); index (user_id, is_read)"],
            ["audit_logs", "Audit trail of staff actions", "actor_id, actor_email, action, entity_type, entity_id, details", "index created_at"],
            ["system_settings", "Booking policy (key/value)", "setting_key, setting_value, description", "PK setting_key"],
        ]),
        Heading(2, "Entity-relationship diagram"),
        Para("The diagram shows the tables with their main columns (PK = primary key, FK = foreign key) and the "
             "cardinalities of the relationships. working_hours, audit_logs and system_settings have no foreign keys; "
             "blocked_times.created_by also references users and is left out of the drawing for readability."),
        Figure(kind="erd", caption="Entity-relationship diagram of the PostgreSQL database", data={"entities": ERD_ENTITIES, "relations": ERD_RELATIONS}),
        Heading(2, "Relationships"),
        Bullets([
            "A user has at most one customer profile and any number of permissions (1:0..1 and 1:N).",
            "A customer has many bookings; a pitch has many bookings, images, facilities, pricing rules and blocked times (1:N).",
            "Every booking has exactly one payment record (1:1, enforced by a unique foreign key); a payment may reference the staff member who confirmed it.",
            "A pricing rule or blocked time without a pitch applies to every pitch.",
        ]),
        Heading(2, "Integrity and concurrency control"),
        Bullets([
            "**Pessimistic locking:** booking creation and rescheduling read the pitch with SELECT ... FOR UPDATE, so concurrent requests for the same pitch are serialised before the overlap check.",
            "**Overlap query:** active bookings (PENDING, CONFIRMED, COMPLETED) and blocked periods overlapping [start, end) are searched inside the same transaction.",
            "**Exclusion constraint (PostgreSQL):** ex_bookings_no_overlap uses btree_gist and tsrange(start_time, end_time, '[)') so the database itself refuses overlapping active bookings on the same pitch.",
            "**Optimistic version column** on bookings detects lost updates during status changes.",
            "Check constraints mirror the domain enumerations, and unique constraints protect email, pitch name, booking reference and payment-per-booking.",
        ]),
        Heading(2, "Status values"),
        Table(caption="Enumerated status values", headers=["Entity", "Values", "Meaning"], widths=[2.8, 6.0, 7.8], rows=[
            ["Booking status", "PENDING, CONFIRMED, COMPLETED, CANCELLED, REJECTED", "PENDING, CONFIRMED and COMPLETED occupy the slot; CANCELLED and REJECTED release it"],
            ["Payment status", "UNPAID, PENDING_VERIFICATION, PAID, REFUNDED", "Only staff can set PAID or REFUNDED"],
            ["Payment method", "CASH_AT_FACILITY, MANUAL_TRANSFER", "No online payment method exists"],
            ["Block type", "MAINTENANCE, BLOCKED, HOLIDAY", "HOLIDAY closes the whole facility"],
            ["Role", "CUSTOMER, EMPLOYEE, ADMIN", "EMPLOYEE rights depend on explicit permissions"],
        ]),
    ]


def implementation() -> list:
    return [
        Heading(1, "Implementation Details"),
        Heading(2, "Booking engine"),
        Para("A reservation request (pitch, date, start time, duration, optional notes) is processed by "
             "BookingService.create inside one database transaction:"),
        Bullets([
            "The pitch row is read with SELECT ... FOR UPDATE (PitchRepository.findByIdForUpdate). Concurrent requests for the same pitch wait here, so the following checks always see the bookings committed by the request before them.",
            "AvailabilityService.validateRules checks the pitch is active, the duration is between the configured minimum and maximum and a multiple of the 30-minute slot, the start is aligned to a slot, at least the minimum lead time in the future and within the booking horizon, the facility is open that day and the whole booking lies inside the opening hours.",
            "AvailabilityService.checkConflicts searches occupying bookings (PENDING, CONFIRMED, COMPLETED) with existing.start < new.end and existing.end > new.start, and blocked periods of the pitch or of the whole facility. Intervals are half-open [start, end), so a booking ending at 18:00 does not clash with one starting at 18:00.",
            "PricingService.calculate prices the booking per 30-minute segment from the hourly price and the percentage of every active pricing rule that applies to that segment (weekend, peak hour, promotion, pitch-specific or global).",
            "The booking is stored with a unique reference (FP-yymmdd-XXXXX), status PENDING (or CONFIRMED when automatic confirmation is enabled), and an UNPAID cash payment record for the same amount; the customer receives an in-app notification and the action is audited.",
            "On PostgreSQL the exclusion constraint ex_bookings_no_overlap rejects any overlapping active booking that might bypass the service, as a last line of defence.",
        ]),
        Table(caption="Overlap decisions of the booking engine (existing confirmed booking 18:00-19:30)",
              headers=["Case", "Requested slot", "Decision"], widths=[4.4, 5.0, 7.2], result_col=None, rows=[
            ["Same start and end", "18:00-19:30", "Refused, 409 SLOT_UNAVAILABLE"],
            ["Same start, shorter / longer", "18:00-19:00, 18:00-20:00", "Refused, 409 SLOT_UNAVAILABLE"],
            ["Inside the existing booking", "18:30-19:00", "Refused, 409 SLOT_UNAVAILABLE"],
            ["Partial overlap at start / end", "17:30-18:30, 19:00-20:00", "Refused, 409 SLOT_UNAVAILABLE"],
            ["Encloses the existing booking", "17:30-20:00", "Refused, 409 SLOT_UNAVAILABLE"],
            ["Adjacent before / after", "16:30-18:00, 19:30-21:00", "Accepted, 201 Created"],
            ["Closed day / outside opening hours", "any slot", "Refused, 422 FACILITY_CLOSED / OUTSIDE_OPERATING_HOURS"],
            ["Maintenance or blocked period", "overlapping the block", "Refused, 409 SLOT_BLOCKED"],
            ["Concurrent overlapping requests", "6 different overlapping windows at once", "Exactly one accepted, the others 409"],
        ], note="Each row is an executed assertion of BookingEngineEdgeCaseTest (see the Actual Test Results chapter); "
                "cancelling a booking returns its slots to AVAILABLE in the availability grid."),
        Heading(2, "Booking status lifecycle"),
        Table(caption="Allowed booking status transitions (BookingStatus.canTransitionTo)",
              headers=["From", "Allowed targets", "Who", "Notes"], widths=[2.6, 4.2, 3.6, 6.2], rows=[
            ["PENDING", "CONFIRMED, REJECTED, CANCELLED", "Staff (confirm, reject, cancel); customer (cancel)", "A rejection or staff cancellation requires a reason."],
            ["CONFIRMED", "CANCELLED, COMPLETED", "Staff; customer may cancel before the cancellation deadline", "Completion is only possible after the start time."],
            ["COMPLETED, CANCELLED, REJECTED", "none (final)", "-", "Any other change returns 409 INVALID_STATUS_TRANSITION."],
        ]),
        Para("PENDING, CONFIRMED and COMPLETED bookings occupy their slot; CANCELLED and REJECTED bookings release it "
             "immediately. Rescheduling by staff repeats the same validation and conflict check while ignoring the booking "
             "being moved, and recalculates the price; the payment amount follows the new price unless the payment is "
             "already PAID or REFUNDED."),
        Heading(2, "Payments"),
        Para("No online payment gateway is integrated, and the system does not pretend otherwise. Each booking has "
             "exactly one payment record with method CASH_AT_FACILITY (default) or MANUAL_TRANSFER:"),
        Table(caption="Payment statuses", headers=["Status", "Set by", "Meaning"], widths=[3.6, 5.0, 8.0], rows=[
            ["UNPAID", "System, when the booking is created", "Nothing received yet; pay in cash at the facility."],
            ["PENDING_VERIFICATION", "Customer (\"I have transferred the money\")", "A manual transfer was reported and waits for staff verification."],
            ["PAID", "Staff with CONFIRM_PAYMENTS", "Cash received or transfer verified; counts as revenue. Not allowed for cancelled or rejected bookings."],
            ["REFUNDED", "Staff with CONFIRM_PAYMENTS", "Money returned for a cancelled or rejected booking; no longer counted as revenue."],
        ]),
        Heading(2, "Administration dashboard and reports"),
        Para("All dashboard figures are database queries executed on every request; none are stored or hard-coded. The "
             "dashboard shows paid revenue (sum of PAID payment amounts), the total number of reservations and the number per "
             "status (pending, confirmed, completed, cancelled, rejected), today's and upcoming reservations, payments awaiting "
             "verification, registered customers, active and deactivated pitches, today's schedule and the most recent "
             "bookings. An automated test compares every dashboard figure with the corresponding rows in the database. Reports "
             "accept a date range and an optional pitch, show bookings, revenue, utilisation, peak hours and customer activity, "
             "and can be exported as CSV."),
        Heading(2, "Frontend"),
        Para("The frontend consists of static HTML pages with vanilla JavaScript modules that call the REST API with fetch. "
             "All dynamic text is HTML-escaped before it is inserted into the page. The customer portal has a home page, "
             "pitch list with filters, pitch details with a live availability grid, a booking page, registration, login and an "
             "account page (bookings, profile, notifications). The administration portal is a single page with sections that "
             "are shown or hidden according to the user's role and permissions; the server checks the same permissions again "
             "on every request, so hiding a menu entry is never the only protection."),
    ]


SCREENSHOT_LIST = [
    ("fpms-01-home.png", "Customer portal: home page with live facility figures", "Pitch count, starting price and opening hours are loaded from the API."),
    ("fpms-02-pitches.png", "Customer portal: pitch list filtered to 5-a-side pitches", "Filters are applied by the API; the result count reflects the response."),
    ("fpms-03-pitch-details.png", "Customer portal: pitch details with pricing rules and the availability grid", "Booked and past slots are disabled; the per-hour price of each slot includes the active pricing rules."),
    ("fpms-04-register.png", "Customer portal: registration form", "Validation messages come from the server."),
    ("fpms-05-login.png", "Customer portal: login form", None),
    ("fpms-06-booking-confirm.png", "Customer portal: reservation confirmation dialog with the server price quote", "43.13 JOD = 90 minutes at 25.00 JOD/h with the +15% peak-hour rule (37.50 x 1.15, rounded half-up)."),
    ("fpms-06-booking.png", "Customer portal: booking confirmation page with reference, price and payment status", "New bookings start as Pending with an Unpaid cash-at-facility payment. This booking was cancelled after the screenshot."),
    ("fpms-07-account.png", "Customer portal: account overview of a signed-in customer", "Upcoming games, totals and unread notifications come from the customer's own records."),
    ("fpms-07b-account-bookings.png", "Customer portal: booking history (upcoming tab)", "Each booking shows its status and payment status (Unpaid, Pending verification, Paid)."),
    ("fpms-08-admin-dashboard.png", "Administration portal: dashboard", "Every figure is calculated from the database on request."),
    ("fpms-09-admin-bookings.png", "Administration portal: booking management", "Confirm, reject, cancel, complete and reschedule actions follow the status lifecycle."),
    ("fpms-10-admin-schedule.png", "Administration portal: schedule (calendar)", None),
    ("fpms-11-admin-hours.png", "Administration portal: working hours, holidays and maintenance", None),
    ("fpms-12-admin-payments.png", "Administration portal: payments", "Cash and manual transfer payments only."),
    ("fpms-13-admin-pitches.png", "Administration portal: pitch management", None),
    ("fpms-14-admin-customers.png", "Administration portal: customers", None),
    ("fpms-15-admin-employees.png", "Administration portal: employees, roles and permissions", None),
    ("fpms-16-admin-pricing.png", "Administration portal: pricing rules", None),
    ("fpms-17-admin-reports.png", "Administration portal: reports with date range and CSV export", None),
    ("fpms-18-admin-settings.png", "Administration portal: booking policy, announcements and audit log", None),
    ("fpms-19-mobile-home.png", "Customer portal at a mobile width (390 px)", "Responsive layout without horizontal scrolling."),
]


def screenshots_chapter() -> list:
    blocks = [Heading(1, "Screenshots of the Working Application"),
              Para("The screenshots below were taken from the application running locally on http://localhost:8080 "
                   "against the PostgreSQL database with its demonstration data. They were not edited. Personal data "
                   "shown belongs to generated demonstration accounts.")]
    missing = []
    for file, caption, note in SCREENSHOT_LIST:
        path = SCREENSHOTS / file
        if not path.exists():
            missing.append([file, caption, "Not captured"])
            continue
        blocks.append(Figure(kind="image", caption=caption, data={"path": str(path), "rel": f"screenshots/{file}"}))
        if note:
            blocks.append(Para(note, "note"))
    if missing:
        blocks.append(Table(caption="Planned screenshots that were not captured", headers=["File", "Page", "Status"],
                            rows=missing, widths=[5.0, 9.0, 2.6], result_col=2))
    return blocks


def methodology(res: Results) -> list:
    bb = res.suite_totals("black-box")
    wb = res.suite_totals("white-box")
    bdd = res.suite_totals("bdd")
    sup = res.suite_totals("supporting")
    e2e = res.suite_totals("e2e")
    info = res.run_info
    return [
        Heading(1, "Testing Methodology"),
        Heading(2, "Test strategy"),
        Para("Testing combines behaviour-driven acceptance tests, black-box API tests and white-box unit tests, all written "
             "with JUnit 5 and executed by Maven Surefire in a single build (mvn clean verify). JaCoCo measures the code "
             "covered by all of them together and fails the build when line coverage drops below 80% or branch coverage "
             "below 75%."),
        Table(caption="Test levels and techniques", headers=["Level", "Technique", "Tools", "Location", "Test cases"],
              widths=[2.6, 4.0, 3.6, 4.4, 2.0], rows=[
            ["Acceptance (BDD)", "Gherkin scenarios per requirement", "Cucumber 7, Spring, MockMvc", "src/test/resources/features, com.fpms.bdd", str(bdd["tests"])],
            ["System / API (black-box)", "Equivalence partitioning, 2-value BVA", "JUnit 5, Spring Boot Test, MockMvc, H2", "com.fpms.blackbox", str(bb["tests"])],
            ["Unit (white-box)", "Statement and branch coverage", "JUnit 5, Mockito", "com.fpms.service (Fr*WhiteBoxTest)", str(wb["tests"])],
            ["End-to-end", "Complete customer and administrator journeys over real HTTP", "JUnit 5, Spring Boot Test (random port), java.net.http", "com.fpms.e2e", str(e2e["tests"])],
            ["Supporting", "Booking engine edge cases, integration and unit tests outside the FR tables", "JUnit 5, Mockito, Spring Boot Test", "com.fpms.integration, com.fpms.service", str(sup["tests"])],
        ]),
        Heading(2, "End-to-end tests"),
        Para("UserJourneyEndToEndTest starts the complete application on a random port and drives it with a real HTTP "
             "client, exactly as the browser pages do. The **customer journey** loads the public pages, registers, logs in, "
             "browses and filters pitches, opens a pitch, checks availability for a date, requests a quote, books (the stored "
             "price must equal the quote and the slot must become BOOKED), finds the booking in the history and the "
             "notifications, cancels it (the slot must become AVAILABLE again) and logs out (the old token must be refused). "
             "The **administrator journey** logs in, reads the dashboard, creates and edits a pitch, reviews pending bookings, "
             "confirms one and rejects another, records a cash payment, adds a maintenance block and checks the schedule and "
             "that the blocked slot cannot be booked, compares report revenue with the payment, exports CSV and checks that a "
             "receptionist, a customer and an anonymous caller get exactly the access their role allows. These tests use "
             "HTTP, not a scripted browser; the HTML/JavaScript pages themselves were checked manually in a browser."),
        Heading(2, "Behaviour-driven development"),
        Para("Each requirement has a feature file written in Gherkin (Given / When / Then / And) using business language. "
             "The scenarios are executable: a shared library of step definitions drives the real REST API through Spring MockMvc "
             "against a freshly seeded database, so every scenario in this report was actually run by Cucumber and its result "
             "is taken from the Cucumber JSON report."),
        Heading(2, "Black-box testing: equivalence partitioning and 2-BVA"),
        Para("Black-box cases treat the running application as a closed box and call the public REST API exactly like the "
             "frontend does. For every input, valid and invalid equivalence classes were identified and one representative "
             "value per class was tested (EP). For every bounded input the two-value boundary value analysis tests each "
             "boundary and its nearest invalid neighbour: minimum - 1 step and minimum, maximum and maximum + 1 step (2-BVA). "
             "The Actual Output column contains the HTTP status and the response summary captured from the real response."),
        Heading(2, "White-box testing: statement and branch coverage"),
        Para("White-box cases are unit tests that call service methods directly, with repositories replaced by Mockito mocks "
             "and a fixed clock. Statement coverage cases (SC) make sure every statement of the method under test executes "
             "at least once; branch coverage cases (BC) exercise both outcomes of every decision (true and false of each if, "
             "loop and ternary condition). The Input Condition column names the method and the statement or branch targeted. "
             "The Actual Output is the value returned or the business error thrown, rendered in a canonical form "
             "(for example \"returns 28.75\" or \"throws 409 SLOT_UNAVAILABLE\")."),
        Heading(2, "JUnit 5 test infrastructure"),
        Bullets([
            "**Spring Boot Test + MockMvc:** API tests run the complete application (security filters, controllers, services, JPA) in-process.",
            "**H2 in PostgreSQL mode** with the same Flyway migrations as production; the database is truncated and re-seeded before every test so tests are independent.",
            "**Fixed clock:** a java.time.Clock bean is fixed to 2026-11-09 08:00, so date-dependent rules (lead time, horizon, deadlines) are deterministic.",
            "**Mockito:** white-box tests isolate one service from the database and from collaborators.",
            "**Evidence recorder:** every EP, 2-BVA, statement and branch test writes its ID, input, expected output, actual output and verdict to target/test-evidence/evidence.jsonl; this report is generated from that file.",
            "**Concurrency tests:** several threads released by a latch submit the same reservation (FR-10) or different overlapping windows (BookingEngineEdgeCaseTest) at the same moment; exactly one may succeed and exactly one row may be stored.",
        ]),
        Heading(2, "Coverage measurement"),
        Para("The JaCoCo Maven plugin instruments the classes during the test phase, writes the HTML report to "
             "target/site/jacoco/index.html and enforces the thresholds in the verify phase (LINE covered ratio >= 0.80, "
             "BRANCH covered ratio >= 0.75; the application main class is excluded)."),
        Heading(2, "Test environment of the reported run"),
        KeyValue([
            ("Executed", info.get("executed", "Not Run")),
            ("Java runtime", info.get("java", "-")),
            ("Operating system", info.get("os", "-")),
            ("Build command", "mvnw clean verify"),
            ("Results source", res.source),
            ("Report generated", info.get("generated", "-")),
        ]),
    ]


# ---------------------------------------------------------------------- results chapters

def coverage_chapter(res: Results) -> list:
    totals = res.coverage_totals()
    blocks = [Orientation(landscape=False), Heading(1, "JaCoCo Coverage Results")]
    if not totals:
        blocks.append(Para("Coverage was not measured in the available results - Not Run.", "note"))
        return blocks
    line_cov, line_tot = totals["LINE"]
    br_cov, br_tot = totals["BRANCH"]
    rows = [[name.title(), f"{c:,}", f"{t - c:,}", f"{t:,}", fmt_pct(c, t)] for name, (c, t) in totals.items()]
    blocks += [
        Heading(2, "Overall coverage"),
        Table(caption="Overall JaCoCo coverage (all automated tests)", headers=["Counter", "Covered", "Missed", "Total", "Coverage"],
              rows=rows, widths=[3.6, 3.0, 3.0, 3.0, 3.0]),
        Heading(2, "Threshold verification"),
        Table(caption="Coverage thresholds enforced by mvn verify", headers=["Metric", "Required", "Achieved", "Status"],
              rows=[["Line coverage", f">= {LINE_THRESHOLD:.0f}%", fmt_pct(line_cov, line_tot),
                     "Met" if pct(line_cov, line_tot) >= LINE_THRESHOLD else "Not met"],
                    ["Branch coverage", f">= {BRANCH_THRESHOLD:.0f}%", fmt_pct(br_cov, br_tot),
                     "Met" if pct(br_cov, br_tot) >= BRANCH_THRESHOLD else "Not met"]],
              widths=[4.4, 3.6, 3.6, 3.6], result_col=3),
        Heading(2, "Coverage by package"),
    ]
    pkg_rows = [[p, str(n), f"{lc}/{lt}", fmt_pct(lc, lt), f"{bc}/{bt}", fmt_pct(bc, bt) if bt else "n/a"]
                for p, lc, lt, bc, bt, n in res.coverage_by_package()]
    blocks.append(Table(caption="Line and branch coverage per package", headers=["Package", "Classes", "Lines", "Line %", "Branches", "Branch %"],
                        rows=pkg_rows, widths=[5.0, 1.8, 2.6, 2.0, 2.6, 2.0]))
    blocks.append(Figure(kind="coverage", caption="Line and branch coverage per package",
                         data={"packages": [(p.replace("com.fpms.", "") or p, pct(lc, lt), pct(bc, bt) if bt else 0.0)
                                            for p, lc, lt, bc, bt, n in res.coverage_by_package()]}))
    blocks.append(Para("The full interactive report (per class, per method, with highlighted source lines) is produced at "
                       "target/site/jacoco/index.html by the same build. The figures above are copied from target/site/jacoco/jacoco.csv "
                       "of the reported run.", "note"))
    return blocks


def summary_chapter(res: Results, cat: list, cfg: dict) -> list:
    blocks = [Heading(1, "Actual Test Results"), Heading(2, "Results by test suite")]
    rows = []
    for label, cat_key in (("BDD acceptance (Cucumber)", "bdd"), ("Black-box API (EP, 2-BVA)", "black-box"),
                           ("White-box unit (statement, branch)", "white-box"), ("End-to-end journeys (HTTP)", "e2e"),
                           ("Supporting tests", "supporting"), ("Total", None)):
        t = res.suite_totals(cat_key)
        rows.append([label, str(t["classes"]), str(t["tests"]), str(t["passed"]), str(t["failures"] + t["errors"]),
                     str(t["skipped"]), f"{t['time']:.1f}"])
    blocks.append(Table(caption="JUnit results reported by Maven Surefire",
                        headers=["Suite", "Classes", "Tests", "Passed", "Failed", "Skipped", "Time (s)"],
                        rows=rows, widths=[5.2, 1.6, 1.6, 1.6, 1.6, 1.6, 1.8]))
    blocks.append(Heading(2, "Results by requirement"))
    rows = []
    for r in cat:
        fr = r["id"]
        f = res.features.get(fr)
        sc_pass = sum(1 for s in f.scenarios if s.result == "Passed") if f else 0
        sc_tot = len(f.scenarios) if f else 0
        cells = [fr, r["title"], f"{sc_pass}/{sc_tot}"]
        all_ok = sc_pass == sc_tot and sc_tot > 0
        for kind in KINDS:
            total = res.count(fr, kind)
            ok = res.count(fr, kind, "Pass")
            cells.append(f"{ok}/{total}")
            all_ok = all_ok and ok == total and total > 0
        cells.append("Pass" if all_ok else ("Not Run" if res.count(fr) == 0 else "Fail"))
        rows.append(cells)
    blocks.append(Table(caption="Passed / designed test cases per requirement",
                        headers=["ID", "Requirement", "BDD", "EP", "2-BVA", "Statement", "Branch", "Result"],
                        rows=rows, widths=[1.3, 4.8, 1.5, 1.5, 1.5, 1.8, 1.6, 1.6], result_col=7))
    totals_line = (f"In total {res.count(kind='EP') + res.count(kind='BVA')} black-box cases "
                   f"({res.count(kind='EP')} EP, {res.count(kind='BVA')} 2-BVA) and "
                   f"{res.count(kind='STATEMENT') + res.count(kind='BRANCH')} white-box cases "
                   f"({res.count(kind='STATEMENT')} statement, {res.count(kind='BRANCH')} branch) were designed; "
                   f"{res.count(outcome='Pass')} passed, {res.count(outcome='Fail')} failed and {res.count(outcome='Not Run')} were not run.")
    blocks.append(Para(totals_line))
    blocks.append(Heading(2, "Defects found and fixed"))
    defects = cfg.get("defects", [])
    if defects:
        blocks.append(Table(caption="Defects found by testing, review and browser checks", headers=["ID", "Defect", "Found by", "Cause and fix", "Status"],
                            rows=[[d["id"], d["title"], d["found_by"], d["cause"] + " Fix: " + d["fix"], d["status"]] for d in defects],
                            widths=[1.3, 3.2, 3.2, 7.2, 1.7]))
    else:
        blocks.append(Para("No defects were recorded."))
    manual = cfg.get("manual_verifications", [])
    if manual:
        blocks.append(Heading(2, "Additional verification on PostgreSQL"))
        blocks.append(Table(caption="Manual verification against the production database", headers=["Check", "Procedure", "Observed result"],
                            rows=[[m["title"], m["description"], m["result"]] for m in manual], widths=[4.0, 7.0, 5.6]))
    supporting = [s for s in res.suites if s["category"] in ("e2e", "supporting")]
    if supporting:
        blocks.append(Heading(2, "End-to-end and supporting tests"))
        blocks.append(Table(caption="Tests outside the per-requirement tables", headers=["Test class", "Tests", "Failed", "Purpose"],
                            rows=[[s["short"], str(s["tests"]), str(s["failures"] + s["errors"]), SUPPORTING_PURPOSE.get(s["short"], "-")] for s in supporting],
                            widths=[5.2, 1.4, 1.4, 8.6]))
    return blocks


SUPPORTING_PURPOSE = {
    "UserJourneyEndToEndTest": "Complete customer journey (register, login, browse, filter, details, availability, quote, book, history, notifications, cancel, logout) and administrator journey (dashboard, create and edit pitch, confirm and reject, cash payment, maintenance block and schedule, report revenue, CSV export, role-based access) over real HTTP against the running application.",
    "BookingEngineEdgeCaseTest": "Booking engine edge cases: same start and end, same start with shorter or longer duration, inside, partial overlap at start and end, enclosing, adjacent before and after, cancellation restoring availability, staff rescheduling into an occupied slot, concurrent overlapping requests, and a day the facility is closed (including the public opening hours).",
    "DemoDataSeederIntegrationTest": "Seeds a month of demonstration bookings and verifies unique references, valid durations, consistent payments, no overlapping active bookings, no bookings during maintenance, that every dashboard figure (status counts, payments awaiting verification, paid revenue) equals the database rows, and that reports, customer details and CSV export work on realistic data.",
    "SettingsServiceTest": "Booking policy settings: reading the policy with defaults, read-only and unknown keys, numeric ranges at both boundaries, duration alignment and ordering, boolean and text values, auditing.",
}


def conclusion(res: Results, cfg: dict) -> list:
    totals = res.coverage_totals()
    all_tests = res.suite_totals()
    cov = (f"line coverage of {fmt_pct(*totals['LINE'])} and branch coverage of {fmt_pct(*totals['BRANCH'])}"
           if totals else "coverage not measured")
    met = bool(totals) and pct(*totals["LINE"]) >= LINE_THRESHOLD and pct(*totals["BRANCH"]) >= BRANCH_THRESHOLD
    return [
        Heading(1, "Conclusion"),
        Para(f"The Football Pitch Management System addresses the problems stated at the beginning of this report: customers "
             f"see live availability and prices and book online, staff manage bookings, schedules, payments and pitches in a "
             f"permission-controlled administration portal, and management sees figures calculated from the recorded data. "
             f"All twenty functional requirements were implemented and specified with executable BDD scenarios. "
             f"The final build executed {all_tests['tests']} automated tests: {all_tests['passed']} passed, "
             f"{all_tests['failures'] + all_tests['errors']} failed and {all_tests['skipped']} were skipped, with a {cov}"
             f"{', above the required 80% and 75%' if met else ''}. The most critical business rule, preventing double "
             f"bookings, is protected by a pessimistic row lock, an overlap query and a PostgreSQL exclusion constraint, and "
             f"was verified by automated edge-case and concurrency tests and manually on PostgreSQL."),
        Para("The limitations in the previous chapter mark the natural next steps: an online payment provider, e-mail or SMS "
             "notifications, a shared token revocation store and automated browser tests."),
    ]


def limitations() -> list:
    return [
        Heading(1, "Limitations"),
        Bullets([
            "The system models a single facility with one currency (JOD by default, configurable in the settings).",
            "Online payment is intentionally not supported: payments are made in cash at the facility or by manual transfer confirmed by staff.",
            "Notifications are in-app only; no e-mail or SMS gateway is integrated.",
            "Revoked token ids are kept in memory: after a server restart a token that was logged out stays usable until it expires, and a multi-instance deployment would need a shared revocation store.",
            "Automated tests run on H2 in PostgreSQL mode; the PostgreSQL-only exclusion constraint and persistence across restarts were verified manually against PostgreSQL rather than in the automated suite.",
            "End-to-end tests drive the application over HTTP; the HTML/JavaScript pages were checked manually in a browser, and there are no automated browser (Selenium/Playwright) tests.",
            "No load or performance testing was carried out.",
            "Uploaded images are stored on the local file system of the server.",
            "The Flyway version used logs a warning that PostgreSQL 18 is newer than the versions it was tested with; migrations validate and run correctly.",
        ]),
    ]


def appendix(res: Results) -> list:
    return [
        Heading(1, "Appendix A \u2014 Reproducing the Results"),
        Para("All results in this report can be reproduced from the source code with the scripts in the scripts folder (Windows):"),
        Table(caption="Commands", headers=["Command", "Effect"], widths=[6.0, 10.6], rows=[
            ["scripts\\run-tests.bat", "Runs every automated test (mvnw clean test)."],
            ["scripts\\generate-coverage.bat", "Runs mvnw clean verify: all tests, JaCoCo report and threshold check."],
            ["scripts\\generate-pdf.bat", "Regenerates this report (PDF, DOCX, Markdown) and the generated documentation from the latest results."],
            ["scripts\\run-app.bat", "Starts the application on http://localhost:8080 (PostgreSQL)."],
        ]),
        Table(caption="Result files", headers=["File", "Content"], widths=[7.0, 9.6], rows=[
            ["target/site/jacoco/index.html", "JaCoCo HTML coverage report"],
            ["target/surefire-reports/", "JUnit XML and text reports"],
            ["target/cucumber-reports/cucumber.html, cucumber.json", "Cucumber BDD reports"],
            ["target/test-evidence/evidence.jsonl", "Recorded EP, 2-BVA, statement and branch test cases"],
            ["docs/submission/results/", "Snapshot of the results used for this report"],
        ]),
    ]


# ---------------------------------------------------------------------- whole document

def build_report(res: Results) -> list:
    cat = load_catalogue()
    cfg = load_config()
    lines = [("Course", cfg["course"]), ("University", cfg["university"]), ("Department", cfg["department"]),
             ("Instructor", cfg["instructor"]), ("Submission date", cfg["submission_date"])]
    executed = res.run_info.get("executed", "Not Run")
    blocks = [Cover(title=cfg["title"], subtitle=cfg["subtitle"], lines=lines, team=cfg["team_members"],
                    note=f"Results generated from the automated test run executed {executed}."),
              Toc()]
    blocks += intro(res, cat, cfg)
    blocks += problem_statement()
    blocks += objectives(res)
    blocks += functional_requirements(res, cat)
    blocks += non_functional(res)
    blocks += architecture(res)
    blocks += database()
    blocks += implementation()
    blocks += screenshots_chapter()
    blocks += methodology(res)
    for n, req in enumerate(cat, start=1):
        blocks += requirement_section(res, n, req)
    blocks += [Orientation(landscape=False)] + summary_chapter(res, cat, cfg)
    blocks += coverage_chapter(res)
    blocks += limitations()
    blocks += conclusion(res, cfg)
    blocks += appendix(res)
    return number_figures(blocks)


def number_figures(blocks: list) -> list:
    n = 0
    for b in blocks:
        if isinstance(b, Figure):
            n += 1
            b.caption = f"Figure {n}: {b.caption}"
    return blocks


# ---------------------------------------------------------------------- generated docs/*.md

def doc_requirements() -> list:
    cat = load_catalogue()
    blocks = [Heading(1, "Functional Requirements"),
              Para("Generated from tools/report/requirements.json, the same catalogue used for the submission report. "
                   "Edit that file and rerun scripts\\generate-pdf.bat instead of editing this page.", "note"),
              Table(caption="Requirement overview", headers=["ID", "Title", "Actor"],
                    rows=[[r["id"], r["title"], r["actor"]] for r in cat], widths=[2, 9, 5])]
    for req in cat:
        blocks.append(Heading(2, f"{req['id']} {req['title']}"))
        blocks.append(KeyValue(rows=[("Actor(s)", req["actor"]), ("Description", req["description"])]))
        blocks.append(Heading(3, "Preconditions"))
        blocks.append(Bullets(req["preconditions"]))
        blocks.append(Heading(3, "Business rules"))
        blocks.append(Bullets(req["rules"]))
        blocks.append(Heading(3, "Implementation"))
        blocks.append(Bullets(req["implementation"]))
    return blocks


def doc_bdd(res: Results) -> list:
    cat = load_catalogue()
    blocks = [Heading(1, "BDD Scenarios"),
              Para("Generated by tools/report/generate_report.py from src/test/resources/features and the Cucumber report "
                   f"of the last run ({res.run_info.get('executed', 'Not Run')}). Do not edit by hand.", "note")]
    for req in cat:
        f = res.features.get(req["id"])
        blocks.append(Heading(2, f"{req['id']} {req['title']}"))
        if not f:
            blocks.append(Para("Not Run - no feature file."))
            continue
        blocks.append(Code(f.text.strip()))
        blocks.append(Table(caption="Scenario results", headers=["#", "Scenario", "Executions", "Result"],
                            rows=[[str(i), s.name, str(s.executions), s.result] for i, s in enumerate(f.scenarios, 1)],
                            widths=[0.8, 10, 2, 2], result_col=3))
    return blocks


def doc_cases(res: Results, kinds: tuple, title: str) -> list:
    cat = load_catalogue()
    blocks = [Heading(1, title),
              Para("Generated from target/test-evidence/evidence.jsonl of the last run "
                   f"({res.run_info.get('executed', 'Not Run')}). Do not edit by hand.", "note")]
    for n, req in enumerate(cat, start=1):
        blocks.append(Heading(2, f"{req['id']} {req['title']}"))
        for b in requirement_tables(res, n, req):
            if isinstance(b, Table) and any(TECHNIQUE[k][0] in b.caption for k in kinds):
                blocks.append(b)
    return blocks


def doc_results(res: Results) -> list:
    cat = load_catalogue()
    cfg = load_config()
    blocks = [Heading(1, "Test Execution Results"),
              Para(f"Generated from the last automated run ({res.run_info.get('executed', 'Not Run')}); source: {res.source}. "
                   "Do not edit by hand - rerun scripts\\generate-pdf.bat.", "note")]
    blocks += summary_chapter(res, cat, cfg)[1:]
    blocks.append(Heading(2, "All test classes"))
    blocks.append(Table(caption="Surefire results per class", headers=["Class", "Category", "Tests", "Failed", "Errors", "Skipped", "Time (s)"],
                        rows=[[s["short"], s["category"], str(s["tests"]), str(s["failures"]), str(s["errors"]), str(s["skipped"]), f"{s['time']:.2f}"]
                              for s in sorted(res.suites, key=lambda s: (s["category"], s["short"]))],
                        widths=[6, 2.4, 1.4, 1.4, 1.4, 1.4, 1.6]))
    return blocks


def doc_coverage(res: Results) -> list:
    blocks = coverage_chapter(res)[1:]
    blocks[0] = Heading(1, "Coverage Report")
    blocks.insert(1, Para(f"Generated from target/site/jacoco/jacoco.csv of the last run ({res.run_info.get('executed', 'Not Run')}). "
                          "Do not edit by hand.", "note"))
    if res.jacoco:
        weakest = sorted(res.jacoco, key=lambda r: -int(r["BRANCH_MISSED"]))[:10]
        blocks.append(Heading(2, "Classes with the most missed branches"))
        blocks.append(Table(caption="Top 10 classes by missed branches", headers=["Class", "Lines covered", "Branches covered", "Branches missed"],
                            rows=[[f"{r['PACKAGE'].replace('com.fpms.', '')}.{r['CLASS']}", f"{r['LINE_COVERED']}/{int(r['LINE_COVERED']) + int(r['LINE_MISSED'])}",
                                   f"{r['BRANCH_COVERED']}/{int(r['BRANCH_COVERED']) + int(r['BRANCH_MISSED'])}", r["BRANCH_MISSED"]] for r in weakest],
                            widths=[7, 3, 3, 3]))
    return blocks
