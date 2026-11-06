# User Guide

Start the application (see [SETUP_AND_DEPLOYMENT.md](SETUP_AND_DEPLOYMENT.md)) and open:

* Customer portal: <http://localhost:8080/>
* Administration portal: <http://localhost:8080/admin/>

## Demo accounts

On the first start with an empty database the application loads demo data (pitches, pricing rules, a maintenance
window, customers, bookings, payments and notifications). These accounts are for evaluation only.

| Role | E-mail | Password | Notes |
|---|---|---|---|
| Administrator | `admin@fpms.local` | `Admin@123` | Full access |
| Employee (duty supervisor) | `staff@fpms.local` | `Staff@123` | Bookings, payments, schedule, customers |
| Employee (receptionist) | `reception@fpms.local` | `Reception@123` | View bookings and schedule, confirm payments |
| Customer | `ahmad@example.com` | `Customer@123` | Has upcoming and past bookings |
| Other customers | `lina@`, `omar@`, `sara@`, `yousef@`, `maya@`, `khaled@`, `noor@example.com` | `Player@123` | |

Demo pitches: Falcon Arena, Royal Stadium, Eagle Park, Night Owl Dome and Olive Grove Pitch; Training Ground B is
inactive (closed for resurfacing) and is not shown to customers.

## Customer portal

### Register and log in

1. Choose **Register**, enter full name, e-mail, phone number and a password (8-64 characters with at least one letter
   and one digit) twice.
2. After registering you are logged in automatically. Use **Log in** / **Log out** in the header afterwards.
3. After 5 wrong passwords the account is locked for 15 minutes.

### Find a pitch

* **Pitches** lists all active pitches with size, surface, location and hourly price.
* Filter by text (name, location, description), size, surface and price range.
* Enter a date, start time and duration and tick *Only show available pitches* to see only pitches free at that time.

### Book a pitch

1. Open a pitch to see its description, photos, facilities, opening hours and pricing rules.
2. Pick a date: the slot grid shows every 30-minute slot as available, booked, blocked (maintenance/holiday) or past.
3. Choose a start time and a duration (60-180 minutes in 30-minute steps). The price is calculated live, including
   weekend, peak-hour or promotion adjustments.
4. Confirm the booking. You receive a booking reference (format `FP-yyMMdd-XXXXX`) and a notification. New bookings are
   **Pending** until staff confirm them (unless the administrator enabled auto-confirmation).

Rules: bookings must start at least 30 minutes from now, at most 30 days ahead, inside the facility and pitch opening
hours, and must not overlap another booking or a blocked period.

### Pay

Online payment is not offered. Pay **cash at the facility**, or make a manual bank transfer and report it from the
booking (enter the transfer reference). Staff then confirm the payment and you are notified.

### My account

* **Profile** - edit name, phone, city, date of birth and preferred position; change your password.
* **My bookings** - upcoming, past and cancelled bookings with status, price and payment status.
* **Cancel** - a pending or confirmed booking can be cancelled up to 24 hours before its start.
* **Notifications** - booking confirmations, status changes, payment updates and announcements; mark one or all as read.

## Administration portal

Log in with an administrator or employee account. Employees only see the sections their permissions allow.

| Section | What you can do |
|---|---|
| Dashboard | Paid revenue; total, today's and upcoming reservations; pending, confirmed, completed and cancelled/rejected counts; payments awaiting verification; customers; active and deactivated pitches; today's schedule; recent bookings. All figures are calculated from the database when the page loads |
| Pitches | Create, edit, activate/deactivate and delete pitches; upload or remove images (JPEG/PNG/WEBP, max 5 MB, up to 8 per pitch) |
| Bookings | Search and filter; confirm, reject, cancel, complete or reschedule a booking |
| Schedule | Calendar of bookings and blocked periods per day and pitch; edit facility working hours |
| Blocked times | Add maintenance, blocked or holiday periods for one pitch or the whole facility; conflicting bookings are cancelled only after confirmation |
| Payments | Confirm cash or transfer payments; record refunds for cancelled or rejected bookings |
| Customers | Search customers, view their bookings, enable or disable an account (administrator) |
| Employees | Create employees or administrators, assign permissions, deactivate accounts (administrator) |
| Pricing | Weekend, peak-hour and promotion rules as percentage changes (-90 % to +200 %) |
| Reports | For a date range: booking trend by status with revenue (daily, weekly or monthly), top pitches, utilisation per pitch and customer activity; CSV export |
| Settings | Booking policy (durations, horizon, lead time, cancellation deadline, auto-confirm) and facility details |
| Audit log | Who changed what and when (administrator) |

### Typical staff workflow

1. Open **Bookings**, filter by status *Pending*, and confirm or reject each request (a reason is sent to the customer
   on rejection).
2. When the customer pays at the desk, open **Payments** and confirm the payment (method *Cash at facility*).
3. After the match, mark the booking **Completed**.
4. For maintenance, add a **Blocked time**. If bookings already exist in that period the portal lists them and asks
   whether to cancel them; confirming cancels those bookings and notifies the customers.
