# Setup and Deployment

## Prerequisites

| Software | Version | Notes |
|---|---|---|
| JDK | 21 | `JAVA_HOME` must point to it (`java -version` shows 21) |
| PostgreSQL | 14 or newer (tested with 18) | Needed to run the application; **not** needed for the tests |
| Maven | not required | The Maven wrapper (`mvnw.cmd` / `mvnw`) downloads Maven automatically |
| Python | 3.10+ (optional) | Only for regenerating the PDF/Markdown report (`scripts\generate-pdf.bat`) |

## 1. Create the database

```sql
CREATE DATABASE football_pitch_db;
```

The tables, constraints and reference data are created automatically by Flyway on the first start. The PostgreSQL
migration enables the `btree_gist` extension (part of the standard PostgreSQL distribution); the database user needs
permission to create it, or an administrator can run `CREATE EXTENSION btree_gist;` in the database beforehand.

## 2. Configure secrets

Secrets are never committed. Provide them in **one** of these ways:

**Option A - local configuration file** (recommended for development). Copy `config/application-local.example.yml` to
`config/application-local.yml` (the copy is git-ignored) and fill in your values:

```yaml
spring:
  datasource:
    username: postgres
    password: <your-postgres-password>
app:
  jwt:
    secret: <random string of at least 32 characters>
```

**Option B - environment variables**

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/football_pitch_db` | JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | (empty) | Database password |
| `JWT_SECRET` | (empty - random key per start) | JWT signing key, at least 32 bytes |
| `SERVER_PORT` | `8080` | HTTP port |
| `UPLOADS_DIR` | `./data/uploads` | Folder for uploaded pitch images |

A random JWT secret can be generated in PowerShell with:

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

## 3. Run

```bat
scripts\run-app.bat
```

or directly `mvnw.cmd spring-boot:run`. Then open <http://localhost:8080/> (customer portal) and
<http://localhost:8080/admin/> (administration). Demo accounts are listed in [USER_GUIDE.md](USER_GUIDE.md).

Demo data is loaded only when the database is empty. To start without demo data set `app.seed.demo-data: false` in
`config/application-local.yml`.

## 4. Test and coverage

| Script | Command | Output |
|---|---|---|
| `scripts\run-tests.bat` | `mvnw.cmd clean test` | Surefire reports in `target/surefire-reports` |
| `scripts\generate-coverage.bat` | `mvnw.cmd clean verify` | All tests + coverage check; `target/site/jacoco/index.html` |
| `scripts\generate-pdf.bat` | `python tools\report\generate_report.py` | Final university PDF and editable Markdown in `docs/submission/` |

The default test run uses in-memory H2. For the PostgreSQL 18 overlap guard and full integration run on an isolated
database, see [Test execution](../README.md#test-execution). Run `generate-coverage.bat` before
`generate-pdf.bat`; the final report uses the Surefire, Cucumber, evidence and JaCoCo files produced by one clean run.

## 5. Build a deployable JAR

```bat
mvnw.cmd clean package -DskipTests
java -jar target\football-pitch-management-system-1.0.0.jar
```

The JAR contains the backend and the web pages. On a server:

* Provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and `JWT_SECRET` as environment variables (or place
  `config/application-local.yml` next to the working directory).
* Put a reverse proxy (for example nginx) with HTTPS in front of port 8080.
* Back up the PostgreSQL database and the uploads folder.
* Disable demo seeding (`app.seed.demo-data=false`) for a real deployment.

## Troubleshooting

| Symptom | Cause / fix |
|---|---|
| `password authentication failed for user "postgres"` | Wrong or missing `DB_PASSWORD` / `config/application-local.yml` |
| `database "football_pitch_db" does not exist` | Create it (step 1) |
| `permission denied to create extension "btree_gist"` | Run `CREATE EXTENSION btree_gist;` as a superuser once |
| `Port 8080 was already in use` | Stop the other process or set `SERVER_PORT` |
| Log warning "No sufficiently long app.jwt.secret configured" | Set `JWT_SECRET`; otherwise users are logged out at every restart |
| `release version 21 not supported` | `JAVA_HOME` points to an older JDK |
