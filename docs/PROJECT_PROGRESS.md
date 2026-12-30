# Project Progress

For the December 26, 2026 PostgreSQL 18 build and current submission results, see the
[final university PDF](submission/Football_Pitch_Management_System_Final_Report.pdf).
The figures below record the November 6, 2026 H2 build.

## Previous baseline results

| Metric | Result |
|---|---|
| Functional requirements implemented | 20 of 20 (FR-01 to FR-20) |
| BDD scenarios (Cucumber) | 118 executed, 118 passed |
| Black-box test cases | 316 (180 EP, 136 2-BVA), all passed |
| White-box test cases | 436 (118 statement, 318 branch), all passed |
| End-to-end journeys (HTTP) | 2, all passed (`UserJourneyEndToEndTest`) |
| Supporting tests | 28, all passed (including `BookingEngineEdgeCaseTest`) |
| JUnit tests executed | 900 passed, 0 failed, 0 skipped (45 test classes) |
| Line coverage (JaCoCo) | 98.0 % - 2,223 of 2,269 lines (required >= 80 %) |
| Branch coverage (JaCoCo) | 92.8 % - 1,140 of 1,228 branches (required >= 75 %) |
| Build | `mvnw clean verify` - BUILD SUCCESS, coverage check met |

The earlier detailed reports (`TEST_EXECUTION_RESULTS.md` and `COVERAGE_REPORT.md`) remain in Git history.

## Phases

| # | Phase | Status | Output |
|---|---|---|---|
| 1 | Inspect workspace, clarify database password, folder and report format | Done | `project-testing` folder used (the requested "project testing" folder did not exist) |
| 2 | Requirements analysis (20 FRs, business rules) | Done | [REQUIREMENTS.md](REQUIREMENTS.md) |
| 3 | Architecture and database design | Done | [ARCHITECTURE.md](ARCHITECTURE.md), [DATABASE_DESIGN.md](DATABASE_DESIGN.md), Flyway migrations |
| 4 | Backend (Spring Boot, security, services, REST API) | Done | `src/main/java`, [API_REFERENCE.md](API_REFERENCE.md), [SECURITY.md](SECURITY.md) |
| 5 | Frontend (customer and admin portals) | Done | `src/main/resources/static` |
| 6 | Demo data | Done | `DemoDataSeeder` (pitches, users, bookings, payments, rules, maintenance window) |
| 7 | Black-box tests (EP, 2-BVA) for all FRs | Done | `com.fpms.blackbox` |
| 8 | White-box tests (statement, branch) for all FRs | Done | `com.fpms.service.*WhiteBoxTest` |
| 9 | BDD feature files and Cucumber step definitions | Done | `src/test/resources/features`, `com.fpms.bdd` |
| 10 | Coverage with JaCoCo and thresholds | Done | `target/site/jacoco/index.html` |
| 11 | Manual verification on PostgreSQL and in the browser | Done | See below |
| 12 | Documentation and README | Done | `docs/`, `README.md` |
| 13 | Academic report (PDF + editable DOCX/Markdown) | Done | `docs/submission/` |
| 14 | Scripts | Done | `scripts/run-app.bat`, `run-tests.bat`, `generate-coverage.bat`, `generate-pdf.bat` |
| 15 | Private GitHub repository | Done | `football-pitch-management-system` (private) |
| 16 | Completion pass: dashboard per-status counts, live opening hours, responsive fixes, booking-engine edge-case and end-to-end tests, report with ERD and screenshots | Historical milestone | The original PDF is in Git history; see the [final submission PDF](submission/Football_Pitch_Management_System_Final_Report.pdf) for current evidence. |

## Manual verification

* **Concurrency on PostgreSQL** - 8 simultaneous booking requests for the same pitch and slot against the running
  application: 1 request returned HTTP 201, 7 returned HTTP 409, and exactly one row was stored.
* **Browser end-to-end** - customer registration, login, search, slot selection, booking, cancellation and
  notifications; administrator dashboard, booking confirmation, payment confirmation, blocked time, pricing and
  reports were exercised in the browser against PostgreSQL.
* **Persistence across a restart** - booking FP-261125-7XPF9 created through the customer portal was still stored
  with the same pitch, time, status, price and payment status after the application was stopped and started again.
* **Dashboard against the database** - 323 bookings = 30 pending + 62 confirmed + 184 completed + 38 cancelled +
  9 rejected, 6 payments awaiting verification and the paid revenue all matched the booking and payment APIs.
* **Responsive layout** - customer pages at 390, 765 and 1265 px and every administration section at 1280 px were
  checked for horizontal overflow and failed network requests; the screenshots are in `docs/submission/screenshots/`.

## Defects found and fixed

| ID | Defect | Fix | Regression tests |
|---|---|---|---|
| DEF-01 | Pitch search with a requested time slot (`onlyAvailable=true`) returned HTTP 500: `PitchService.isRequestedSlotFree` called the transactional `BookingService.quote`, and a handled business exception inside it marked the surrounding read transaction rollback-only | `BookingService.quote` declared with `noRollbackFor = ApiException.class` | EP-05-09, EP-10-09 |
| DEF-02 | The administration dashboard showed totals but no counts per booking status and no count of payments awaiting verification | `DashboardDto`/`DashboardService` return per-status counts and the `PENDING_VERIFICATION` payment count | `DemoDataSeederIntegrationTest` |
| DEF-03 | The home page showed hard-coded opening hours that did not match the configured working hours | `/api/public/info` returns the working hours; the home page derives the range and open days from them | `BookingEngineEdgeCaseTest` |
| DEF-04 | Horizontal scrolling on the home page at tablet widths; schedule week grid and admin side-by-side tables clipped at laptop widths | Nested grid collapses below 1000 px; narrower week-grid columns; side-by-side admin panels stack below 1500 px | Manual browser check |

## Decisions

* **Payments**: cash at the facility or manual transfer confirmed by staff only; no online payment provider.
* **Double booking**: pessimistic lock + overlap query + PostgreSQL exclusion constraint (defence in depth).
* **Test results in the report** are generated from recorded evidence of the real run; nothing is typed by hand, and
  any test case without a recorded result is reported as "Not Run".
* **Secrets** are kept in the git-ignored `config/application-local.yml` or environment variables.

## Known limitations

* Single facility and currency (JOD by default, configurable).
* Notifications are in-app only (no e-mail or SMS).
* The token revocation list is in memory (lost on restart, not shared between instances).
* Automated tests run on H2; the PostgreSQL exclusion constraint was verified manually.
* End-to-end tests drive the application over HTTP; there are no automated browser (Selenium/Playwright) tests, and
  the UI was tested manually.
* No load or performance testing was carried out.
* Uploaded images are stored on the server's local file system.
* The Flyway version in use logs a warning that PostgreSQL 18 is newer than its tested versions; migrations validate
  and run correctly.
