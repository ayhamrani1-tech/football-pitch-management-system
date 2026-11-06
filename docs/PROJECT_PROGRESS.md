# Project Progress

Status: **complete** - all phases delivered. Last full build: 2026-11-06 18:33 (`mvnw clean verify`, Java 21.0.12,
Windows 11).

## Final results (from the last automated run)

| Metric | Result |
|---|---|
| Functional requirements implemented | 20 of 20 (FR-01 to FR-20) |
| BDD scenarios (Cucumber) | 118 executed, 118 passed (757 steps) |
| Black-box test cases | 316 (180 EP, 136 2-BVA), all passed |
| White-box test cases | 436 (118 statement, 318 branch), all passed |
| Supporting tests | 15, all passed |
| JUnit tests executed | 885 passed, 0 failed, 0 skipped (43 test classes) |
| Line coverage (JaCoCo) | 97.4 % (required >= 80 %) |
| Branch coverage (JaCoCo) | 92.8 % (required >= 75 %) |
| Build | `mvnw clean verify` - BUILD SUCCESS, coverage check met |

Detailed and always up-to-date numbers: [TEST_EXECUTION_RESULTS.md](TEST_EXECUTION_RESULTS.md) and
[COVERAGE_REPORT.md](COVERAGE_REPORT.md) (generated from the build output).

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
| 12 | Documentation (14 documents) and README | Done | `docs/`, `README.md` |
| 13 | Academic report (PDF + editable DOCX/Markdown) | Done | `docs/submission/` |
| 14 | Scripts | Done | `scripts/run-app.bat`, `run-tests.bat`, `generate-coverage.bat`, `generate-pdf.bat` |
| 15 | Private GitHub repository | Done | `football-pitch-management-system` (private) |

## Manual verification

* **Concurrency on PostgreSQL** - 8 simultaneous booking requests for the same pitch and slot against the running
  application: 1 request returned HTTP 201, 7 returned HTTP 409, and exactly one row was stored.
* **Browser end-to-end** - customer registration, login, search, slot selection, booking, cancellation and
  notifications; administrator dashboard, booking confirmation, payment confirmation, blocked time, pricing and
  reports were exercised in the browser against PostgreSQL.

## Defects found and fixed

| ID | Defect | Fix | Regression tests |
|---|---|---|---|
| DEF-01 | Pitch search with a requested time slot (`onlyAvailable=true`) returned HTTP 500: `PitchService.isRequestedSlotFree` called the transactional `BookingService.quote`, and a handled business exception inside it marked the surrounding read transaction rollback-only | `BookingService.quote` declared with `noRollbackFor = ApiException.class` | EP-05-09, EP-10-09 |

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
* No automated browser (Selenium/Playwright) tests; the UI was tested manually.
* Uploaded images are stored on the server's local file system.
