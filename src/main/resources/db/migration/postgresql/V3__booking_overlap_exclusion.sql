-- PostgreSQL-only defence in depth against double bookings.
-- Even if two transactions bypassed the application-level pessimistic lock,
-- the database itself refuses two active bookings with overlapping time ranges
-- on the same pitch.
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE bookings
    ADD CONSTRAINT ex_bookings_no_overlap
    EXCLUDE USING gist (
        pitch_id WITH =,
        tsrange(start_time, end_time, '[)') WITH &&
    )
    WHERE (status IN ('PENDING', 'CONFIRMED', 'COMPLETED'));
