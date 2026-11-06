-- H2 (test database) has no exclusion constraints; overlap protection in tests
-- relies on the application-level pessimistic lock in BookingService.
SELECT 1;
