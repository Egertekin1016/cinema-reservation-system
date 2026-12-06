-- Keeps the next 10 days populated whenever the application opens a
-- screening list. Existing reservations and past screenings are untouched.
CREATE OR REPLACE PROCEDURE ensure_upcoming_screenings()
LANGUAGE plpgsql
AS $$
DECLARE
    v_today DATE := (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Istanbul')::DATE;
    v_cinema_count INTEGER;
BEGIN
    SELECT COUNT(*)
    INTO v_cinema_count
    FROM cinemas c
    WHERE c.city = 'Ankara'
      AND c.cinema_name <> 'Kampüs Sineması';

    IF v_cinema_count < 22 THEN
        RAISE EXCEPTION
            'Otomatik seans üretimi için en az 22 uygun Ankara sineması gerekli; bulunan: %',
            v_cinema_count;
    END IF;

    WITH film_ranked AS (
        SELECT f.film_id,
               f.title,
               f.release_date,
               ROW_NUMBER() OVER (ORDER BY f.film_id) AS film_no
        FROM films f
        WHERE f.is_active = TRUE
    ),
    cinema_ranked AS (
        SELECT c.cinema_id,
               ROW_NUMBER() OVER (ORDER BY c.cinema_name) AS cinema_no
        FROM cinemas c
        WHERE c.city = 'Ankara'
          AND c.cinema_name <> 'Kampüs Sineması'
    ),
    days AS (
        SELECT (v_today + day_offset)::DATE AS show_date
        FROM generate_series(0, 10) AS offsets(day_offset)
    ),
    times AS (
        SELECT TIME '12:00' AS show_time
        UNION ALL
        SELECT TIME '19:00'
    ),
    copies AS (
        SELECT 0 AS copy_shift
        UNION ALL
        SELECT 1
    ),
    schedule AS (
        SELECT f.film_id,
               f.release_date,
               ((f.film_no * 2 - 2 + cp.copy_shift
                 + ((d.show_date - DATE '2000-01-01') * 11))
                    % v_cinema_count) + 1 AS cinema_no,
               d.show_date,
               t.show_time
        FROM film_ranked f
        CROSS JOIN days d
        CROSS JOIN times t
        CROSS JOIN copies cp
    )
    INSERT INTO screenings (film_id, auditorium_id, starts_at, ticket_price)
    SELECT s.film_id,
           a.auditorium_id,
           (s.show_date + s.show_time) AT TIME ZONE 'Europe/Istanbul',
           145.00 + ((s.cinema_no % 3) * 5.00)
    FROM schedule s
    JOIN cinema_ranked c ON c.cinema_no = s.cinema_no
    JOIN auditoriums a ON a.cinema_id = c.cinema_id
                      AND a.auditorium_name = 'Salon 1'
    WHERE (s.release_date IS NULL OR s.release_date <= s.show_date)
      AND (s.show_date + s.show_time) AT TIME ZONE 'Europe/Istanbul'
          > CURRENT_TIMESTAMP
    ON CONFLICT (auditorium_id, starts_at) DO NOTHING;
END;
$$;

-- Safe to run again: unique auditorium/start-time constraints prevent repeats.
CALL ensure_upcoming_screenings();

SELECT f.title AS film,
       COUNT(s.screening_id) FILTER (
           WHERE s.status = 'SCHEDULED'
             AND s.starts_at > CURRENT_TIMESTAMP
       ) AS upcoming_screenings
FROM films f
LEFT JOIN screenings s ON s.film_id = f.film_id
WHERE f.is_active = TRUE
GROUP BY f.film_id, f.title
ORDER BY f.title;
