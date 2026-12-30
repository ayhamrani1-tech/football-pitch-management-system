# Security

## Authentication

* **Passwords** are stored only as BCrypt hashes (strength 10, `app.security.bcrypt-strength`). The password policy is
  8-64 characters with at least one letter and one digit; registration also requires a matching confirmation.
* **Login** returns a JWT signed with HMAC-SHA256. The token carries a random id (`jti`), the user id, e-mail and role,
  and expires after `app.jwt.expiration-minutes` (480 minutes by default).
* **Logout** adds the token id to a revocation list until the token's own expiry; revoked tokens are rejected by
  `JwtAuthenticationFilter`. The list is held in memory, so after a server restart a logged-out token stays usable until
  it expires (see Limitations).
* **Lockout**: after 5 consecutive failed logins (`app.security.max-failed-logins`) the account is locked for 15 minutes
  (`app.security.lockout-minutes`) and login returns HTTP 423 `ACCOUNT_LOCKED`. A successful login resets the counter.
* **Uniform failure message**: wrong e-mail and wrong password both return "Invalid email or password", so account
  existence is not revealed.
* **Every request reloads the user**: the filter accepts a valid token only if the account still exists, is enabled and
  is not locked. Disabling a user or changing an employee's permissions therefore takes effect immediately.

## Authorisation (RBAC)

| Role | Access |
|---|---|
| CUSTOMER | Own profile, own bookings, own notifications, public catalogue |
| EMPLOYEE | Administration endpoints allowed by the permissions granted to that employee |
| ADMIN | Everything, including pitches, employees, pricing, settings, customer status and audit log |

Employee permissions: `VIEW_BOOKINGS`, `MANAGE_BOOKINGS`, `CONFIRM_PAYMENTS`, `VIEW_SCHEDULE`, `MANAGE_SCHEDULE`,
`VIEW_CUSTOMERS`, `VIEW_REPORTS`.

Enforcement happens in three places:

1. URL rules in `SecurityConfig` (`/api/admin/**` requires ADMIN or EMPLOYEE, every other `/api/**` except the public
   catalogue and register/login requires authentication).
2. Method rules on each admin endpoint (`@PreAuthorize("hasRole('ADMIN')")` or `@perm.check(authentication, 'PERMISSION')`).
3. Service-level checks (`PermissionService.require`) for sensitive operations, plus ownership checks: a customer asking
  for another customer's booking receives 404, so references cannot be probed.

Administrators cannot remove their own ADMIN role or deactivate their own account.

## Input handling

* All request bodies are validated in the service layer (`ValidationRules` and per-service validators); errors return
  HTTP 400 with per-field messages.
* Database access uses JPA/JPQL with bound parameters only; no SQL is built from user input.
* Image uploads: maximum 5 MB, only JPEG, PNG or WEBP. The file signature (magic bytes) is checked, not just the
  declared type; files are saved under a random UUID name and paths are normalised to stay inside the upload folder.
* The frontend HTML-escapes every server-provided value with the shared `esc()` helper (`js/core.js`) before inserting
  it into the page.

## HTTP hardening

* Stateless API: no server session, no authentication cookies; CSRF protection is therefore not applicable and disabled.
* Security headers: `Content-Security-Policy` (`default-src 'self'; script-src 'self'; frame-ancestors 'none'; ...`),
  `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`.
* Error responses never contain stack traces or exception messages (`server.error.include-*: never`,
  `GlobalExceptionHandler`); unexpected errors return a generic `INTERNAL_ERROR`.

## Secrets management

No secret is stored in the repository.

| Secret | Provided by |
|---|---|
| Database password | `DB_PASSWORD` environment variable or `config/application-local.yml` |
| JWT signing key (at least 32 bytes) | `JWT_SECRET` environment variable or `config/application-local.yml` |

`config/application-local.yml` is imported optionally at start-up and is listed in `.gitignore`. If no JWT secret (or one
shorter than 32 bytes) is configured, the application generates a random key at start-up and logs a warning; tokens then
become invalid after a restart.

The demo accounts created by `DemoDataSeeder` (see [README.md](../README.md#application-startup)) are intended for evaluation only.
Disable demo seeding (`app.seed.demo-data: false`) or change those passwords before any real use.

## Auditing

Security-relevant and administrative actions (registration, login, lockout, booking status changes, payments, pitch,
pricing, schedule, employee and settings changes) are written to `audit_logs` with actor, action, entity and timestamp,
and can be viewed by administrators.

## Limitations

* The token revocation list is in memory: it is lost on restart and not shared between multiple instances.
* There is no rate limiting apart from the per-account login lockout.
* HTTPS must be provided by a reverse proxy or the hosting platform; the application itself listens on plain HTTP.
