-- Run only after the 32 cinemas, Salon 1 rooms and seats from seed.sql exist.
-- This preserves screening IDs and any existing reservations/seat coordinates.
BEGIN;

CREATE TEMP TABLE campus_auditorium_map ON COMMIT DROP AS
SELECT old_a.auditorium_id AS old_auditorium_id,
       new_a.auditorium_id AS new_auditorium_id
FROM cinemas old_c
JOIN auditoriums old_a ON old_a.cinema_id = old_c.cinema_id
JOIN cinemas new_c ON new_c.cinema_name = CASE old_a.auditorium_name
    WHEN 'Salon 1' THEN 'Ankara Paribu Cineverse (Armada)'
    WHEN 'Salon 2' THEN 'Ankara Vera Park Cinevizyon'
    WHEN 'Salon 3' THEN 'Cermodern Sinema'
    WHEN 'Salon 4' THEN 'Ankara Kült Kavaklıdere'
END
JOIN auditoriums new_a ON new_a.cinema_id = new_c.cinema_id
                       AND new_a.auditorium_name = 'Salon 1'
WHERE old_c.cinema_name = 'Kampüs Sineması';

DO $$
BEGIN
    IF (SELECT COUNT(*) FROM campus_auditorium_map) <> 4 THEN
        RAISE EXCEPTION 'Aktarım durduruldu: Kampüs salonları veya hedef sinemalar eksik.';
    END IF;
END;
$$;

CREATE TEMP TABLE campus_seat_map ON COMMIT DROP AS
SELECT old_s.seat_id AS old_seat_id,
       new_s.seat_id AS new_seat_id
FROM seats old_s
JOIN campus_auditorium_map am
  ON am.old_auditorium_id = old_s.auditorium_id
JOIN seats new_s
  ON new_s.auditorium_id = am.new_auditorium_id
 AND new_s.row_label = old_s.row_label
 AND new_s.seat_number = old_s.seat_number;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM cinemas old_c
        JOIN auditoriums old_a ON old_a.cinema_id = old_c.cinema_id
        LEFT JOIN campus_auditorium_map am
          ON am.old_auditorium_id = old_a.auditorium_id
        WHERE old_c.cinema_name = 'Kampüs Sineması'
          AND am.old_auditorium_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Aktarım durduruldu: salon eşlemesi eksik.';
    END IF;
    IF EXISTS (
        SELECT 1
        FROM reservation_seats rs
        JOIN seats s ON s.seat_id = rs.seat_id
        JOIN campus_auditorium_map am
          ON am.old_auditorium_id = s.auditorium_id
        LEFT JOIN campus_seat_map sm ON sm.old_seat_id = rs.seat_id
        WHERE sm.new_seat_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Aktarım durduruldu: rezervasyon koltuğu eşleşmedi.';
    END IF;
END;
$$;

UPDATE reservation_seats rs
SET seat_id = sm.new_seat_id
FROM campus_seat_map sm
WHERE rs.seat_id = sm.old_seat_id;

UPDATE screenings sc
SET auditorium_id = am.new_auditorium_id
FROM campus_auditorium_map am
WHERE sc.auditorium_id = am.old_auditorium_id;

UPDATE seat_claims claim
SET seat_id = sm.new_seat_id
FROM campus_seat_map sm
WHERE claim.seat_id = sm.old_seat_id;

-- Campus is left empty for review. Run remove_campus_cinema.sql only after
-- verifying the migrated screening and reservation in the application.
COMMIT;
