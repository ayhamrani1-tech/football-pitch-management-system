-- Facility-wide working hours (one row per day of week)
INSERT INTO working_hours (day_of_week, is_open, open_time, close_time) VALUES
    ('MONDAY',    TRUE, '08:00', '23:00'),
    ('TUESDAY',   TRUE, '08:00', '23:00'),
    ('WEDNESDAY', TRUE, '08:00', '23:00'),
    ('THURSDAY',  TRUE, '08:00', '23:00'),
    ('FRIDAY',    TRUE, '10:00', '23:00'),
    ('SATURDAY',  TRUE, '08:00', '23:00'),
    ('SUNDAY',    TRUE, '08:00', '23:00');

-- System booking policies
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
    ('booking.slot-interval-minutes',     '30',   'Granularity of booking start times and durations'),
    ('booking.min-duration-minutes',      '60',   'Minimum booking duration'),
    ('booking.max-duration-minutes',      '180',  'Maximum booking duration'),
    ('booking.max-advance-days',          '30',   'How many days ahead a booking may be made'),
    ('booking.min-lead-minutes',          '30',   'Minimum minutes between now and the booking start'),
    ('booking.cancellation-deadline-hours','24',  'Customers may cancel up to this many hours before start'),
    ('booking.auto-confirm',              'false','Automatically confirm new bookings'),
    ('facility.name',                     'Golden Goal Sports Park', 'Facility display name'),
    ('facility.currency',                 'JOD',  'Currency code for prices'),
    ('facility.phone',                    '+962 6 555 0101', 'Facility contact phone'),
    ('facility.address',                  'Al-Jubeiha, Amman, Jordan', 'Facility address');
