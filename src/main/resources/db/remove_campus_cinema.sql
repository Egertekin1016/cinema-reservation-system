-- Run only after migrate_campus_cinema.sql and after action-time confirmation.
BEGIN;
DO $$
DECLARE
    v_cinema_id BIGINT;
BEGIN
    SELECT cinema_id INTO v_cinema_id
    FROM cinemas
    WHERE cinema_name = 'Kampüs Sineması';

    IF v_cinema_id IS NULL THEN
        RAISE NOTICE 'Kampüs Sineması zaten silinmiş.';
        RETURN;
    END IF;

    IF EXISTS (
        SELECT 1
        FROM auditoriums a
        JOIN screenings s ON s.auditorium_id = a.auditorium_id
        WHERE a.cinema_id = v_cinema_id
    ) THEN
        RAISE EXCEPTION 'Silme durduruldu: Kampüs Sineması salonlarında hâlâ seans var.';
    END IF;

    DELETE FROM auditoriums WHERE cinema_id = v_cinema_id;
    DELETE FROM cinemas WHERE cinema_id = v_cinema_id;
END;
$$;
COMMIT;
