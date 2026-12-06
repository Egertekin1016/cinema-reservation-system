-- Run once in pgAdmin against cinema_reservation.
BEGIN;

ALTER TABLE reservations
    ADD COLUMN IF NOT EXISTS unit_ticket_price NUMERIC(8, 2),
    ADD COLUMN IF NOT EXISTS discount_percent SMALLINT NOT NULL DEFAULT 0;

-- Existing tickets retain their screening price and have no discount recorded.
UPDATE reservations r
SET unit_ticket_price = sc.ticket_price
FROM screenings sc
WHERE sc.screening_id = r.screening_id
  AND r.unit_ticket_price IS NULL;

ALTER TABLE reservations
    ALTER COLUMN unit_ticket_price SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_reservations_unit_ticket_price') THEN
        ALTER TABLE reservations ADD CONSTRAINT ck_reservations_unit_ticket_price
            CHECK (unit_ticket_price >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_reservations_discount_percent') THEN
        ALTER TABLE reservations ADD CONSTRAINT ck_reservations_discount_percent
            CHECK (discount_percent BETWEEN 0 AND 100);
    END IF;
END;
$$;

CREATE UNIQUE INDEX IF NOT EXISTS ux_app_users_email_lower
    ON app_users (LOWER(email));

CREATE OR REPLACE PROCEDURE reserve_seats(
    IN p_user_id BIGINT,
    IN p_screening_id BIGINT,
    IN p_seat_ids BIGINT[],
    INOUT p_reservation_id BIGINT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_auditorium_id BIGINT;
    v_valid_seat_count INTEGER;
    v_starts_at TIMESTAMPTZ;
    v_ticket_price NUMERIC(8, 2);
    v_discount_percent SMALLINT := 0;
BEGIN
    IF p_seat_ids IS NULL OR cardinality(p_seat_ids) = 0 THEN
        RAISE EXCEPTION 'En az bir koltuk seçilmelidir.';
    END IF;

    SELECT auditorium_id, starts_at, ticket_price
    INTO v_auditorium_id, v_starts_at, v_ticket_price
    FROM screenings
    WHERE screening_id = p_screening_id
      AND status = 'SCHEDULED'
      AND starts_at > CURRENT_TIMESTAMP;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Seans bulunamadı veya rezervasyona açık değil.';
    END IF;

    IF EXTRACT(ISODOW FROM v_starts_at AT TIME ZONE 'Europe/Istanbul') = 3 THEN
        v_discount_percent := 20;
        v_ticket_price := ROUND(v_ticket_price * 0.80, 2);
    END IF;

    SELECT COUNT(DISTINCT s.seat_id)
    INTO v_valid_seat_count
    FROM unnest(p_seat_ids) AS requested(seat_id)
    JOIN seats s ON s.seat_id = requested.seat_id
                AND s.auditorium_id = v_auditorium_id;

    IF v_valid_seat_count <> cardinality(p_seat_ids) THEN
        RAISE EXCEPTION 'Koltuklardan biri geçersiz, başka salona ait veya listede tekrarlı.';
    END IF;

    INSERT INTO reservations (user_id, screening_id, unit_ticket_price, discount_percent)
    VALUES (p_user_id, p_screening_id, v_ticket_price, v_discount_percent)
    RETURNING reservation_id INTO p_reservation_id;

    INSERT INTO reservation_seats (reservation_id, seat_id)
    SELECT p_reservation_id, requested.seat_id
    FROM unnest(p_seat_ids) AS requested(seat_id);

    INSERT INTO seat_claims (screening_id, seat_id, reservation_id)
    SELECT p_screening_id, requested.seat_id, p_reservation_id
    FROM unnest(p_seat_ids) AS requested(seat_id);
END;
$$;

COMMIT;
