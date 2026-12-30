# Football Pitch Management System

## Project description

A web application for booking football pitches and managing a sports facility, built as a Software Engineering
university project. Customers browse and filter pitches, check real-time availability, get live price quotes, book and
cancel slots, view their booking history and receive notifications. Staff manage pitches, booking requests, schedules,
working hours, maintenance periods, payments, pricing, customers, employees and reports.

Payments are made in cash at the facility or by manual transfer confirmed by staff; there is no online payment.
Double booking is prevented by a pessimistic row lock on the pitch, an overlap query and, on PostgreSQL, a
`btree_gist` exclusion constraint.

## Technology stack

- Java 21, Spring Boot 3.5 (Web, Security, Data JPA, Validation), Lombok
- PostgreSQL, Flyway
- JWT authentication (JJWT)
- HTML, CSS and JavaScript
- Maven (via the Maven Wrapper)
- JUnit 5, Mockito, Cucumber 7, H2 (default test database), JaCoCo

## Prerequisites

- JDK 21, with `JAVA_HOME` pointing to it
- PostgreSQL 14 or newer (tested with 18), needed to run the application
- Git

A separate Maven installation is not required; `mvnw.cmd` (Windows) and `./mvnw` (Linux/macOS) download it.

## PostgreSQL setup

Create an empty database:

```sql
CREATE DATABASE football_pitch_db;
```

Flyway creates the schema and reference data on the first start from `src/main/resources/db/migration/`. The
PostgreSQL migration enables the `btree_gist` extension, so the database user needs permission to create it, or an
administrator can run this once in `football_pitch_db`:

```sql
CREATE EXTENSION btree_gist;
```

## Environment configuration

Provide the database password and a JWT secret in one of these ways.

**Local file:** copy `config/application-local.example.yml` to `config/application-local.yml` (git-ignored) and fill
in your values:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/football_pitch_db
    username: postgres
    password: <your-postgres-password>
app:
  jwt:
    secret: <random string of at least 32 characters>
```

**Environment variables:**

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/football_pitch_db` | JDBC URL of the database |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | _(empty)_ | Database password - never commit it |
| `JWT_SECRET` | _(empty)_ | Token signing secret, at least 32 bytes. If unset, a random key is generated at each start |
| `SERVER_PORT` | `8080` | HTTP port |
| `UPLOADS_DIR` | `./data/uploads` | Folder for uploaded pitch images |

To generate a random JWT secret in PowerShell:

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

## Application startup

```bat
mvnw.cmd spring-boot:run
```

On Linux/macOS use `./mvnw spring-boot:run`. To build and run a deployable JAR:

```bat
mvnw.cmd clean package -DskipTests
java -jar target\football-pitch-management-system-1.0.0.jar
```

An empty database is filled with demonstration data on the first start. To skip it, set `app.seed.demo-data: false`
in `config/application-local.yml`. These demo accounts are for evaluation only:

| Role | E-mail | Password |
|---|---|---|
| Administrator | `admin@fpms.local` | `Admin@123` |
| Employee | `staff@fpms.local` | `Staff@123` |
| Receptionist | `reception@fpms.local` | `Reception@123` |
| Customer | `ahmad@example.com` | `Customer@123` |
| Other demo customers (e.g. `lina@example.com`) | listed under Customers in the admin portal | `Player@123` |

## Test execution

The suite contains, for each of the 20 functional requirements, Cucumber BDD scenarios, black-box tests
(equivalence partitioning and 2-BVA) and white-box tests (statement and branch coverage), plus integration and
end-to-end tests.

The default run uses in-memory H2 in PostgreSQL mode and needs no PostgreSQL. The PostgreSQL-only
exclusion-constraint test is skipped in this mode.

```bat
mvnw.cmd clean test
```

Results are written to `target/surefire-reports/` and `target/cucumber-reports/`.

To run the full suite on PostgreSQL, including the exclusion-constraint test, start a disposable PostgreSQL instance
on `127.0.0.1:55432`, create an empty `fpms_verification` database and enable `btree_gist` in its `public` schema.
Then, in PowerShell:

```powershell
$schema = 'fpms_test_' + [Guid]::NewGuid().ToString('N').Substring(0, 12)
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://127.0.0.1:55432/fpms_verification?currentSchema=$schema,public"
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME = 'org.postgresql.Driver'
$env:SPRING_FLYWAY_DEFAULT_SCHEMA = $schema
$env:SPRING_FLYWAY_SCHEMAS = $schema
# Set SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD for the disposable database.
.\mvnw.cmd clean verify '-Dfpms.test.postgresql=true'
```

Test fixture resets on PostgreSQL are restricted to that database and a dedicated `fpms_test_*` schema.

## JaCoCo generation

```bat
mvnw.cmd clean verify
```

This runs all tests and enforces the minimum coverage
of 80% of lines and 75% of branches. The HTML report is at `target/site/jacoco/index.html`, with `jacoco.csv` and
`jacoco.xml` in the same folder.

## Application URLs

- Main (customer portal): <http://localhost:8080/>
- Admin portal: <http://localhost:8080/admin/>

## Documentation

- [Functional requirements](docs/REQUIREMENTS.md)
- [Final report (PDF)](docs/submission/Football_Pitch_Management_System_Final_Report.pdf) and
  [Markdown source](docs/submission/Football_Pitch_Management_System_Final_Report.md), with the recorded test evidence
  in `docs/submission/results/`
- [Code explanation in Arabic](docs/CODE_EXPLANATION_AR.md)
- [Architecture](docs/ARCHITECTURE.md), [database design](docs/DATABASE_DESIGN.md),
  [API reference](docs/API_REFERENCE.md) and [security](docs/SECURITY.md)

To regenerate the final report after `mvnw.cmd clean verify`, run `scripts\generate-pdf.bat` (requires Python 3.10+).
Add `--check` to validate without overwriting the report.
