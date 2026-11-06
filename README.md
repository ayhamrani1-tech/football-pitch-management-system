# Football Pitch Management System

A web application for booking football pitches and managing a sports facility, built as a Software Engineering
university project. Customers browse pitches, check real-time availability, book and cancel slots and receive
notifications; staff manage pitches, booking requests, schedules, maintenance periods, payments, pricing, employees and
reports. Payments are made in cash at the facility or by manual transfer confirmed by staff - there is no online payment.

## Features

**Customer portal** - registration and login, profile management, pitch browsing with search and filters
(text, size, surface, price, availability at a given time), pitch details with photos and facilities, a 30-minute slot
grid, live price quotes, booking with a unique reference, cancellation within the deadline, booking history and in-app
notifications.

**Administration portal** - dashboard, pitch management with image upload, booking request handling (confirm, reject,
cancel, complete, reschedule), schedule calendar and working hours, maintenance/blocked/holiday periods, payment
confirmation and refunds, customer management, employees with role-based permissions, pricing rules (weekend, peak
hour, promotion), reports with CSV export, booking-policy settings and an audit log.

**Double-booking prevention** - pessimistic row lock on the pitch, an overlap query, and on PostgreSQL a `btree_gist`
exclusion constraint, so two active bookings can never overlap on the same pitch, even under concurrent requests.

## Technology

Java 21, Spring Boot 3.5 (Web, Security, Data JPA), PostgreSQL, Flyway, JWT, HTML/CSS/JavaScript, Maven,
JUnit 5, Mockito, Cucumber 7, JaCoCo.

## Quick start (Windows)

1. Install JDK 21 and PostgreSQL, then create the database: `CREATE DATABASE football_pitch_db;`
2. Create `config/application-local.yml` (git-ignored) with your database password and a JWT secret:

   ```yaml
   spring:
     datasource:
       password: <your-postgres-password>
   app:
     jwt:
       secret: <random string of at least 32 characters>
   ```

3. Start the application: `scripts\run-app.bat`
4. Open <http://localhost:8080/> (customers) or <http://localhost:8080/admin/> (staff).

Demo accounts (created automatically in an empty database):

| Role | E-mail | Password |
|---|---|---|
| Administrator | `admin@fpms.local` | `Admin@123` |
| Employee | `staff@fpms.local` | `Staff@123` |
| Receptionist | `reception@fpms.local` | `Reception@123` |
| Customer | `ahmad@example.com` | `Customer@123` |

Full instructions, environment variables and deployment notes: [docs/SETUP_AND_DEPLOYMENT.md](docs/SETUP_AND_DEPLOYMENT.md).

## Tests and coverage

| Command | Purpose |
|---|---|
| `scripts\run-tests.bat` | Run all automated tests (no PostgreSQL needed - H2 in PostgreSQL mode) |
| `scripts\generate-coverage.bat` | `mvnw clean verify`: all tests plus JaCoCo check (line >= 80 %, branch >= 75 %); report at `target/site/jacoco/index.html` |
| `scripts\generate-pdf.bat` | Regenerate the submission report and generated docs from the latest results |

The suite contains, for each of the 20 functional requirements, Cucumber BDD scenarios, black-box tests
(equivalence partitioning and 2-BVA) and white-box tests (statement and branch coverage). Actual results of the last
run are in [docs/TEST_EXECUTION_RESULTS.md](docs/TEST_EXECUTION_RESULTS.md) and
[docs/COVERAGE_REPORT.md](docs/COVERAGE_REPORT.md).

## Submission report

`docs/submission/Football_Pitch_Management_System_Testing_Report.pdf` - academic report with, for every requirement,
the full BDD description and Tables N-1 (EP), N-2 (2-BVA), N-3 (statement coverage) and N-4 (branch coverage), plus
architecture, database design, methodology, JaCoCo results and test summary. Editable sources: the `.docx` and `.md`
files in the same folder. Cover-page placeholders (course, team, instructor, date) are set in
`docs/submission/report-config.json`.

## Documentation

| Document | Content |
|---|---|
| [PROJECT_PROGRESS.md](docs/PROJECT_PROGRESS.md) | Phases, status and final results |
| [REQUIREMENTS.md](docs/REQUIREMENTS.md) | The 20 functional requirements with rules |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, packages, key flows |
| [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) | Tables, constraints, concurrency control |
| [API_REFERENCE.md](docs/API_REFERENCE.md) | REST endpoints and error codes |
| [SECURITY.md](docs/SECURITY.md) | Authentication, RBAC, hardening, secrets |
| [USER_GUIDE.md](docs/USER_GUIDE.md) | How to use both portals |
| [SETUP_AND_DEPLOYMENT.md](docs/SETUP_AND_DEPLOYMENT.md) | Installation, configuration, deployment |
| [TEST_STRATEGY.md](docs/TEST_STRATEGY.md) | Test levels and techniques |
| [BDD_SCENARIOS.md](docs/BDD_SCENARIOS.md) | All Gherkin features with results (generated) |
| [BLACK_BOX_TEST_CASES.md](docs/BLACK_BOX_TEST_CASES.md) | EP and 2-BVA tables (generated) |
| [WHITE_BOX_TEST_CASES.md](docs/WHITE_BOX_TEST_CASES.md) | Statement and branch coverage tables (generated) |
| [TEST_EXECUTION_RESULTS.md](docs/TEST_EXECUTION_RESULTS.md) | Results per suite, class and requirement (generated) |
| [COVERAGE_REPORT.md](docs/COVERAGE_REPORT.md) | JaCoCo results (generated) |

## Project structure

```
src/main/java/com/fpms     config, domain, dto, exception, repository, security, service, web
src/main/resources         application.yml, db/migration (Flyway), static (web pages)
src/test/java/com/fpms     bdd, blackbox, service (white-box), integration, support
src/test/resources         features (Gherkin), application-test.yml
tools/report               report generator (Python: ReportLab, python-docx)
scripts                    run-app, run-tests, generate-coverage, generate-pdf
docs                       documentation and docs/submission (PDF, DOCX, Markdown)
```

## Limitations

Single facility and currency; no online payment by design; in-app notifications only (no e-mail/SMS); the token
revocation list is kept in memory; the PostgreSQL exclusion constraint is verified manually because automated tests
run on H2; the browser UI was tested manually.
