CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE bookings
    ADD CONSTRAINT bookings_no_overlapping_tutor_slots
    EXCLUDE USING gist (
        tutor_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
    )
    WHERE (tutor_id IS NOT NULL AND status IN ('ASSIGNED', 'CONFIRMED', 'IN_PROGRESS'));
