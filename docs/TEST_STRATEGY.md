# Test Strategy

The test suite is fully automated and runs with one command:

```bat
mvnw.cmd clean verify
```

The build fails if any test fails or if JaCoCo line coverage drops below 80 % or branch coverage below 75 %.
Actual numbers from the last run are in [TEST_EXECUTION_RESULTS.md](TEST_EXECUTION_RESULTS.md) and
[COVERAGE_REPORT.md](COVERAGE_REPORT.md).

## Test levels

| Level | Technique | Location | Runs against |
|---|---|---|---|
| Acceptance (BDD) | Gherkin scenarios executed by Cucumber 7 | `src/test/resources/features/FR-*.feature`, `com.fpms.bdd` | Full Spring context, MockMvc, H2 |
| Black-box API | Equivalence partitioning (EP) and two-value boundary value analysis (2-BVA) | `com.fpms.blackbox.FrNN*BlackBoxTest` | Full Spring context, MockMvc, H2 |
| White-box unit | Statement coverage (SC) and branch coverage (BC) | `com.fpms.service.FrNN*WhiteBoxTest` | Services with Mockito mocks, fixed clock |
| End-to-end | Complete customer and administrator journeys | `com.fpms.e2e.UserJourneyEndToEndTest` | Application on a random port, real HTTP client, H2 |
| Supporting | Booking engine edge cases, integration and unit tests outside the per-requirement tables | `BookingEngineEdgeCaseTest`, `DemoDataSeederIntegrationTest`, `SettingsServiceTest` | Spring context / Mockito |
| Manual | Concurrency and persistence on real PostgreSQL, browser checks of every page | - | Running application |

Every functional requirement FR-01 to FR-20 has one feature file, one black-box class and one white-box class.

## End-to-end journeys

`UserJourneyEndToEndTest` starts the whole application on a random port and uses `java.net.http.HttpClient`, so
requests pass through the real servlet container, security filters and static resource handling.

* **Customer:** public pages load -> register -> login -> browse and filter pitches -> pitch details -> availability for
  a date -> price quote -> book (stored price equals the quote, slot becomes BOOKED) -> booking history and notification
  -> cancel (slot becomes AVAILABLE again) -> logout (the old token is refused with 401).
* **Administrator:** admin page loads -> login -> dashboard -> create and edit a pitch -> review pending bookings ->
  confirm one, reject another (confirming the rejected one returns 409) -> record a cash payment -> add maintenance and
  see it in the schedule (booking into it returns 409) -> report revenue equals the payment -> CSV export -> role checks
  (receptionist, customer and anonymous caller each get exactly their allowed access).

These are HTTP-level tests; the HTML/JavaScript pages are checked manually in a browser.

## Booking engine edge cases

`BookingEngineEdgeCaseTest` books around an existing confirmed booking (18:00-19:30) and asserts the decision for:
same start and end, same start shorter/longer, inside, partial overlap at the start and at the end, enclosing
(all 409 `SLOT_UNAVAILABLE`), adjacent before and after (201). It also checks that cancelling restores the slots in the
availability grid, that staff cannot reschedule into an occupied slot, that six concurrent requests for different
overlapping windows admit exactly one booking, and that a closed weekday refuses bookings (422 `FACILITY_CLOSED`) and
appears as closed in the public facility information.

## Black-box design

* **Equivalence partitioning** - each input is split into valid and invalid classes (for example: e-mail valid /
  malformed / already registered). One test case is derived per class; test ids are `EP-NN-xx`.
* **2-BVA** - for every bounded input, the values just outside and exactly on each boundary are tested
  (min - 1, min, max, max + 1). Examples: name length 1/2/100/101, duration 30/60/180/210 minutes, booking horizon
  30/31 days, cancellation deadline 24 h. Test ids are `BVA-NN-xx`.
* Black-box tests call the real HTTP API through MockMvc and assert the status code, error code and response fields.

## White-box design

* **Statement coverage** - test cases are chosen so that each statement of the method under test executes at least once
  (ids `SC-NN-xx`).
* **Branch coverage** - every decision is driven to both outcomes (`-> TRUE` / `-> FALSE` in the input condition column;
  ids `BC-NN-xx`).
* Services are instantiated directly with Mockito mocks for repositories and collaborators (`ServiceFixture`), and a
  fixed `Clock` (Monday 2026-11-09 08:00) makes time-dependent rules deterministic.

## Recording actual results

Test tables in the report are not written by hand. Each EP, BVA, SC and BC test records its id, input condition,
input, expected output and the **actual output observed at run time** through the `Evidence` helper
(`com.fpms.support.Evidence`) into `target/test-evidence/evidence.jsonl`. The helpers (`ApiTestSupport.bb` for
black-box and `WhiteBox` for white-box tests) compare the actual with the expected outcome, record Pass or Fail
accordingly and then assert the same comparison, so a recorded Fail always fails the build as well. The report generator (`tools/report/generate_report.py`) builds every table from that file,
from the Surefire XML reports, the Cucumber JSON report and `target/site/jacoco/jacoco.csv`. A test id that appears in
the sources but has no recorded result is shown as **Not Run**.

## Test data and isolation

* Tests use the `test` profile (`src/test/resources/application-test.yml`): in-memory H2 in PostgreSQL mode with the same
  Flyway migrations, a fixed clock, a fixed JWT secret and demo data without random bookings.
* `TestDataResetter` restores the demo data before each black-box test and each Cucumber scenario, so tests are
  independent of execution order.
* The PostgreSQL-only exclusion constraint cannot run on H2; double-booking prevention is tested automatically through
  the lock and overlap query (including an 8-thread concurrent booking test) and was verified manually on PostgreSQL.

## BDD

Feature files use business language (actors such as "customer Ahmad", "the administrator", "receptionist Dana").
Step definitions in `PitchBookingSteps` drive the REST API through MockMvc. The Cucumber suite (`CucumberSuite`) runs
on the JUnit Platform as part of `mvn verify` and writes `target/cucumber-reports/cucumber.{json,html}`.

## Coverage

JaCoCo instruments all tests. `mvn verify` produces `target/site/jacoco/index.html` (browsable) and `jacoco.csv`, and the
`jacoco:check` goal enforces the thresholds for the whole bundle.

## Defect handling

A defect found by a test is fixed in the code, never by weakening the test. Defects found during the project are
listed in the submission report (section "Defects found and fixed").
