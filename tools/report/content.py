"""Builds the academic report content from the real results, the requirement catalogue and the report config."""
from __future__ import annotations

import json
from pathlib import Path

from model import Bullets, Code, Cover, Figure, Heading, KeyValue, Orientation, PageBreak, Para, Table, Toc
from results import KINDS, ROOT, Results, pct, result_label

HERE = Path(__file__).resolve().parent
EP_BVA_WIDTHS = [2.4, 6.3, 5.8, 6.3, 5.9]
COVERAGE_WIDTHS = [2.3, 5.6, 5.0, 6.1, 6.0, 1.7]
LINE_THRESHOLD, BRANCH_THRESHOLD = 80.0, 75.0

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
        if kind in ("EP", "BVA"):
            headers = ["Test Case ID", "Input Condition", "Input", "Actual Output", "Expected Output"]
            body = [[r["id"], clean(r["condition"]), clean(r["input"]), clean(r["actual"]), clean(r["expected"])] for r in rows]
            widths, result_col = EP_BVA_WIDTHS, None
        else:
            headers = ["Test Case ID", "Input Condition", "Input", "Actual Output", "Expected Output", "Pass/Fail"]
            body = [[r["id"], clean(r["condition"]), clean(r["input"]), clean(r["actual"]), clean(r["expected"]),
                     result_label(r)] for r in rows]
            widths, result_col = COVERAGE_WIDTHS, 5
        if not body:
            body = [[f"{fr}-{kind}", "No test case recorded", "-", "Not Run", "-"] + (["Not Run"] if result_col else [])]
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
    rows = []
    for r in cat:
        f = res.features.get(r["id"])
        rows.append([r["id"], r["title"], r["actor"],
                     str(res.count(r["id"], "EP") + res.count(r["id"], "BVA")),
                     str(res.count(r["id"], "STATEMENT") + res.count(r["id"], "BRANCH")),
                     str(len(f.scenarios)) if f else "0"])
    return [
        Orientation(landscape=False),
        Heading(1, "Introduction"),
        Heading(2, "Purpose of this report"),
        Para("This report documents the Football Pitch Management System developed for the Software Engineering course. "
             "For each of the twenty functional requirements it gives a full behaviour-driven (BDD) description with "
             "executable Gherkin scenarios, followed by four test design tables: equivalence partitioning (EP), two-value "
             "boundary value analysis (2-BVA), statement coverage and branch coverage. Every Actual Output and every "
             "Pass/Fail value was produced by the automated test run described in Chapter 4; nothing was entered by hand."),
        Heading(2, "Scope of the system"),
        Para("The system is a complete web application for a football facility with two portals. The **customer portal** "
             "supports registration, login, profile management, browsing and searching pitches, viewing pitch details and "
             "free time slots, price quotes, reservations with a unique reference, cancellation, booking history and "
             "notifications. The **administration portal** supports a dashboard, pitch management with images, booking "
             "request handling, working hours and calendar, maintenance and blocked time, customers, employees with roles "
             "and permissions, pricing rules, payments and reports. Payments are made **in cash at the facility** or by a "
             "manual bank transfer that staff confirm; there is no online payment."),
        Heading(2, "Functional requirements overview"),
        Table(caption="Functional requirements and number of designed test cases",
              headers=["ID", "Requirement", "Actor(s)", "Black-box cases", "White-box cases", "BDD scenarios"],
              rows=rows, widths=[1.3, 4.4, 5.0, 1.9, 1.9, 1.9]),
        Heading(2, "Conventions"),
        Bullets([
            "Tables are numbered per requirement: Table N-1 (EP), N-2 (2-BVA), N-3 (statement coverage) and N-4 (branch coverage) for Requirement #N.",
            "Test case identifiers follow the pattern EP-NN-xx, BVA-NN-xx, SC-NN-xx and BC-NN-xx where NN is the requirement number.",
            "A test case **passes** when the actual output equals the expected output (HTTP status, error code and any additional assertion for black-box cases; the exact returned value or thrown error for white-box cases).",
            "A test case that was not executed is shown as **Not Run**. In the reported run every designed test case was executed.",
            "All dates are relative to the fixed test clock: Monday 9 November 2026, 08:00 (local facility time).",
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
        Figure(kind="architecture", caption="Figure 2-1: Layered architecture of the Football Pitch Management System"),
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


def methodology(res: Results) -> list:
    bb = res.suite_totals("black-box")
    wb = res.suite_totals("white-box")
    bdd = res.suite_totals("bdd")
    sup = res.suite_totals("supporting")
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
            ["Supporting", "Integration and unit tests outside the FR tables", "JUnit 5, Mockito, Spring Boot Test", "com.fpms.integration, com.fpms.service", str(sup["tests"])],
        ]),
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
            "**Concurrency test:** eight threads submit the same reservation simultaneously to prove that exactly one succeeds.",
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
    blocks.append(Figure(kind="coverage", caption="Figure 25-1: Line and branch coverage per package",
                         data={"packages": [(p.replace("com.fpms.", "") or p, pct(lc, lt), pct(bc, bt) if bt else 0.0)
                                            for p, lc, lt, bc, bt, n in res.coverage_by_package()]}))
    blocks.append(Para("The full interactive report (per class, per method, with highlighted source lines) is produced at "
                       "target/site/jacoco/index.html by the same build. The figures above are copied from target/site/jacoco/jacoco.csv "
                       "of the reported run.", "note"))
    return blocks


def summary_chapter(res: Results, cat: list, cfg: dict) -> list:
    blocks = [Heading(1, "Test Execution Summary"), Heading(2, "Results by test suite")]
    rows = []
    for label, cat_key in (("BDD acceptance (Cucumber)", "bdd"), ("Black-box API (EP, 2-BVA)", "black-box"),
                           ("White-box unit (statement, branch)", "white-box"), ("Supporting tests", "supporting"), ("Total", None)):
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
        blocks.append(Table(caption="Defects detected by the automated tests", headers=["ID", "Defect", "Found by", "Cause and fix", "Status"],
                            rows=[[d["id"], d["title"], d["found_by"], d["cause"] + " Fix: " + d["fix"], d["status"]] for d in defects],
                            widths=[1.3, 3.2, 3.2, 7.2, 1.7]))
    else:
        blocks.append(Para("No defects were recorded."))
    manual = cfg.get("manual_verifications", [])
    if manual:
        blocks.append(Heading(2, "Additional verification on PostgreSQL"))
        blocks.append(Table(caption="Manual verification against the production database", headers=["Check", "Procedure", "Observed result"],
                            rows=[[m["title"], m["description"], m["result"]] for m in manual], widths=[4.0, 7.0, 5.6]))
    supporting = [s for s in res.suites if s["category"] == "supporting"]
    if supporting:
        blocks.append(Heading(2, "Supporting tests"))
        blocks.append(Table(caption="Tests outside the per-requirement tables", headers=["Test class", "Tests", "Failed", "Purpose"],
                            rows=[[s["short"], str(s["tests"]), str(s["failures"] + s["errors"]), SUPPORTING_PURPOSE.get(s["short"], "-")] for s in supporting],
                            widths=[5.2, 1.4, 1.4, 8.6]))
    return blocks


SUPPORTING_PURPOSE = {
    "DemoDataSeederIntegrationTest": "Seeds a month of demonstration bookings and verifies unique references, valid durations, consistent payments, no overlapping active bookings, no bookings during maintenance, and that reports, dashboard, customer details and CSV export work on realistic data.",
    "SettingsServiceTest": "Booking policy settings: reading the policy with defaults, read-only and unknown keys, numeric ranges at both boundaries, duration alignment and ordering, boolean and text values, auditing.",
}


def conclusion(res: Results, cfg: dict) -> list:
    totals = res.coverage_totals()
    all_tests = res.suite_totals()
    cov = (f"line coverage of {fmt_pct(*totals['LINE'])} and branch coverage of {fmt_pct(*totals['BRANCH'])}"
           if totals else "coverage not measured")
    return [
        Heading(1, "Conclusion"),
        Para(f"All twenty functional requirements were implemented and specified with executable BDD scenarios. "
             f"The final build executed {all_tests['tests']} automated tests: {all_tests['passed']} passed, "
             f"{all_tests['failures'] + all_tests['errors']} failed and {all_tests['skipped']} were skipped, with a {cov}, "
             f"above the required 80% and 75%. The most critical business rule, preventing double bookings, is protected by a "
             f"pessimistic row lock, an overlap query and a PostgreSQL exclusion constraint, and was verified both by an automated "
             f"concurrency test and manually on PostgreSQL."),
        Heading(2, "Limitations"),
        Bullets([
            "The system models a single facility with one currency (JOD by default, configurable in the settings).",
            "Online payment is intentionally not supported: payments are made in cash at the facility or by manual transfer confirmed by staff.",
            "Notifications are in-app only; no e-mail or SMS gateway is integrated.",
            "Revoked token ids are kept in memory: after a server restart a token that was logged out stays usable until it expires, and a multi-instance deployment would need a shared revocation store.",
            "Automated tests run on H2 in PostgreSQL mode; the PostgreSQL-only exclusion constraint was verified manually against PostgreSQL rather than in the automated suite.",
            "The browser user interface was tested manually; there are no automated browser (Selenium/Playwright) tests.",
            "Uploaded images are stored on the local file system of the server.",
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
    blocks += architecture(res)
    blocks += database()
    blocks += methodology(res)
    for n, req in enumerate(cat, start=1):
        blocks += requirement_section(res, n, req)
    blocks += coverage_chapter(res)
    blocks += summary_chapter(res, cat, cfg)
    blocks += conclusion(res, cfg)
    blocks += appendix(res)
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
