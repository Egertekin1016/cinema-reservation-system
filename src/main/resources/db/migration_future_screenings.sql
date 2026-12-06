-- Adds upcoming sessions for every active non-Doomsday film.
-- Past sessions and existing reservations are kept intact.
BEGIN;

WITH film_ranked AS (
    SELECT film_id, title,
           ROW_NUMBER() OVER (ORDER BY title) AS film_no
    FROM films
    WHERE is_active = TRUE
      AND title <> 'Avengers: Doomsday'
), cinema_ranked AS (
    SELECT cinema_id,
           ROW_NUMBER() OVER (ORDER BY cinema_name) AS cinema_no
    FROM cinemas
    WHERE city = 'Ankara'
      AND cinema_name NOT IN (
          'Kampüs Sineması',
          'Ankara Paribu Cineverse (Armada)',
          'Ankara Vera Park Cinevizyon',
          'Cermodern Sinema',
          'Ankara Kült Kavaklıdere'
      )
), today AS (
    SELECT (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Istanbul')::date AS today
), days AS (
    SELECT today + 1 AS show_date, 1 AS day_no FROM today
    UNION ALL SELECT today + 2, 2 FROM today
    UNION ALL SELECT today + 3, 3 FROM today
    UNION ALL SELECT today + 4, 4 FROM today
), times AS (
    SELECT TIME '12:00' AS show_time
    UNION ALL SELECT TIME '19:00'
), copies AS (
    SELECT 0 AS copy_shift
    UNION ALL SELECT 1
), schedule AS (
    SELECT f.film_id,
           ((f.film_no * 2 - 2 + cp.copy_shift
             + (d.day_no - 1) * 11) % 28) + 1 AS cinema_no,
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
       145.00 + ((c.cinema_no % 3) * 5.00)
FROM schedule s
JOIN cinema_ranked c ON c.cinema_no = s.cinema_no
JOIN auditoriums a ON a.cinema_id = c.cinema_id
                   AND a.auditorium_name = 'Salon 1'
ON CONFLICT (auditorium_id, starts_at) DO NOTHING;

COMMIT;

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
