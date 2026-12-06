INSERT INTO genres (genre_name)
VALUES
    ('Bilim Kurgu'),
    ('Dram'),
    ('Animasyon'),
    ('Macera')
ON CONFLICT (genre_name) DO NOTHING;


INSERT INTO cinemas (cinema_name, address, city)
VALUES
    ('Ankara Taurus Cinemarine', 'Ankara', 'Ankara'),
    ('Ankara Prestige (Nata Vega)', 'Ankara', 'Ankara'),
    ('Ankara Arcadium', 'Ankara', 'Ankara'),
    ('Ankara Büyülü Fener Kızılay', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Antares)', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (ANKAmall)', 'Ankara', 'Ankara'),
    ('Ankara Forum CINEMApink by maximum', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Panora)', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Atlantis)', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Cepa)', 'Ankara', 'Ankara'),
    ('Ankara Çankaya Gordion AVM World CineZone', 'Ankara', 'Ankara'),
    ('Ankara Yenimahalle A City Cinevizyon', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Podium)', 'Ankara', 'Ankara'),
    ('Ankara Bilkent Cinevizyon', 'Ankara', 'Ankara'),
    ('Ankara Prestige (Subayevleri Vega)', 'Ankara', 'Ankara'),
    ('Ankara Optimum Avşar', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Metromall)', 'Ankara', 'Ankara'),
    ('Ankara 365 AVM CINEMApink by maximum', 'Ankara', 'Ankara'),
    ('Ankara Keçiören Cinefora', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Atakule)', 'Ankara', 'Ankara'),
    ('Ankara Polatlı Kartaltepe AVM D Vizyon', 'Ankara', 'Ankara'),
    ('Ankara Next Level Cinegold', 'Ankara', 'Ankara'),
    ('Ankara Beypazarı Belediyesi Cankara Sineması', 'Ankara', 'Ankara'),
    ('Ankara Kalecik Belediye Sineması', 'Ankara', 'Ankara'),
    ('Ankara Metropol Avşar', 'Ankara', 'Ankara'),
    ('Ankara Büyülü Fener Bahçelievler', 'Ankara', 'Ankara'),
    ('Ankara Prestige (Kentpark)', 'Ankara', 'Ankara'),
    ('Ankara Kızılırmak', 'Ankara', 'Ankara'),
    ('Ankara Paribu Cineverse (Armada)', 'Ankara', 'Ankara'),
    ('Ankara Vera Park Cinevizyon', 'Ankara', 'Ankara'),
    ('Cermodern Sinema', 'Ankara', 'Ankara'),
    ('Ankara Kült Kavaklıdere', 'Ankara', 'Ankara')
ON CONFLICT (cinema_name, address) DO NOTHING;


INSERT INTO auditoriums (cinema_id, auditorium_name)
SELECT cinema_id, 'Salon 1'
FROM cinemas
WHERE city = 'Ankara'
ON CONFLICT (cinema_id, auditorium_name) DO NOTHING;


INSERT INTO seats (
    auditorium_id,
    row_label,
    seat_number,
    is_accessible
)
SELECT
    a.auditorium_id,
    CHR(64 + row_no),
    seat_no,
    FALSE
FROM auditoriums a
JOIN cinemas c ON c.cinema_id = a.cinema_id
CROSS JOIN generate_series(1, 5) AS row_no
CROSS JOIN generate_series(1, 8) AS seat_no
WHERE c.city = 'Ankara'
  AND a.auditorium_name = 'Salon 1'
ON CONFLICT (auditorium_id, row_label, seat_number) DO NOTHING;

INSERT INTO app_users (full_name, email, password_hash, role_id)
SELECT
    'Sistem Yöneticisi',
    'admin@cinema.local',
    '210000$Gbo6n5mLOpdTAuwvHceW0g==$rJbPMYWlISoRCUyFXsLqwqkULnsLwWQmvQPBHG8N4wQ=',
    role_id
FROM roles
WHERE role_name = 'ADMIN'
ON CONFLICT (email) DO NOTHING;


INSERT INTO app_users (full_name, email, password_hash, role_id)
SELECT
    'Sinema Çalışanı',
    'staff@cinema.local',
    '210000$zHVO2+329LbXzwcpDSjNUA==$MwwIJRZu4p2sON6pse4w+NYFkLyB5dW0eT25ebaPQcI=',
    role_id
FROM roles
WHERE role_name = 'STAFF'
ON CONFLICT (email) DO NOTHING;


INSERT INTO app_users (full_name, email, password_hash, role_id)
SELECT
    'Demo Müşteri',
    'customer@cinema.local',
    '210000$vj3r+Sjfw3gMKk9p3oDLnA==$jBPYM1kWeAFLHOtZQ/7jOzoHJtWs929DULJSCpfh6oY=',
    role_id
FROM roles
WHERE role_name = 'CUSTOMER'
ON CONFLICT (email) DO NOTHING;

-- Movie-poster catalogue data for the JavaFX film browser.
INSERT INTO genres (genre_name)
VALUES ('Aksiyon'), ('Animasyon'), ('Bilim Kurgu'), ('Macera')
ON CONFLICT (genre_name) DO NOTHING;

INSERT INTO films (
    title, synopsis, duration_minutes, age_rating, release_date, poster_path
)
SELECT sample.title, sample.synopsis, sample.duration_minutes,
       sample.age_rating, sample.release_date, sample.poster_path
FROM (
    VALUES
        ('Avengers: Age of Ultron', 'Avengers ekibi, dünyayı tehdit eden yapay zekâ Ultron ile karşı karşıya gelir.', 141, '13+', DATE '2015-04-22', '/posters/ageofultron.jpg'),
        ('The Avengers', 'Dünyayı tehdit eden bir güce karşı kahramanlar bir araya gelir.', 143, '13+', DATE '2012-04-25', '/posters/avengers2012.jpg'),
        ('Cars', 'Şimşek McQueen, yeni arkadaşlar edindiği Radyatör Kasabası’nda kendini keşfeder.', 117, 'GENEL', DATE '2006-06-09', '/posters/cars.jpg'),
        ('Coco', 'Müzik tutkunu Miguel, ailesinin geçmişini keşfetmek için renkli bir yolculuğa çıkar.', 105, 'GENEL', DATE '2017-11-22', '/posters/coco.jpg'),
        ('Avengers: Doomsday', 'Avengers kahramanları, yeni ve büyük bir tehdide karşı güçlerini birleştirir.', 150, '13+', DATE '2026-12-18', '/posters/doomsday.jpg'),
        ('Avengers: Endgame', 'Kahramanlar, evrendeki yıkımın ardından son bir mücadele için bir araya gelir.', 181, '13+', DATE '2019-04-26', '/posters/endgame.jpg'),
        ('The Incredibles', 'Süper güçlerini gizleyen bir aile, dünyayı kurtarmak için yeniden harekete geçer.', 115, '7+', DATE '2004-11-05', '/posters/incredibles.jpg'),
        ('Avengers: Infinity War', 'Avengers ve müttefikleri, Thanos’un evreni ele geçirme planını durdurmaya çalışır.', 149, '13+', DATE '2018-04-27', '/posters/infinitywar.jpg'),
        ('Soul', 'Bir müzisyenin ruhu, yaşamın anlamını keşfetmek üzere sıra dışı bir yolculuğa çıkar.', 100, 'GENEL', DATE '2020-12-25', '/posters/soul.jpg'),
        ('Toy Story 5', 'Woody, Buzz ve oyuncak arkadaşları yeni bir maceraya atılır.', 105, 'GENEL', DATE '2026-06-19', '/posters/toystory5.jpg'),
        ('Onward', 'İki elf kardeş, babalarıyla bir gün daha geçirebilmek için büyülü bir yolculuğa çıkar.', 102, '7+', DATE '2020-03-06', '/posters/onward.jpg')
) AS sample(title, synopsis, duration_minutes, age_rating, release_date, poster_path)
WHERE NOT EXISTS (
    SELECT 1 FROM films existing WHERE existing.title = sample.title
);

UPDATE films AS f
SET poster_path = sample.poster_path
FROM (
    VALUES
        ('Avengers: Age of Ultron', '/posters/ageofultron.jpg'),
        ('The Avengers', '/posters/avengers2012.jpg'),
        ('Cars', '/posters/cars.jpg'),
        ('Coco', '/posters/coco.jpg'),
        ('Avengers: Doomsday', '/posters/doomsday.jpg'),
        ('Avengers: Endgame', '/posters/endgame.jpg'),
        ('The Incredibles', '/posters/incredibles.jpg'),
        ('Avengers: Infinity War', '/posters/infinitywar.jpg'),
        ('Soul', '/posters/soul.jpg'),
        ('Toy Story 5', '/posters/toystory5.jpg'),
        ('Onward', '/posters/onward.jpg')
) AS sample(title, poster_path)
WHERE f.title = sample.title;

INSERT INTO film_genres (film_id, genre_id)
SELECT f.film_id, g.genre_id
FROM films f
JOIN genres g ON
    (f.title LIKE 'Avengers:%' AND g.genre_name IN ('Aksiyon', 'Bilim Kurgu', 'Macera'))
    OR (f.title = 'The Avengers' AND g.genre_name IN ('Aksiyon', 'Bilim Kurgu', 'Macera'))
    OR (f.title IN ('Cars', 'Coco', 'The Incredibles', 'Toy Story 5', 'Onward')
        AND g.genre_name IN ('Animasyon', 'Macera'))
    OR (f.title = 'Soul' AND g.genre_name IN ('Animasyon', 'Dram'))
ON CONFLICT DO NOTHING;

-- Multiple cinema choices with two daily showtimes; the same title is
-- available simultaneously in two cinemas. General titles receive a rolling
-- four-day schedule; Doomsday screenings follow its December 18, 2026 release.
WITH film_ranked AS (
    SELECT film_id, title, ROW_NUMBER() OVER (ORDER BY title) AS film_no
    FROM films
    WHERE title IN (
        'Avengers: Age of Ultron', 'The Avengers', 'Cars', 'Coco',
        'Avengers: Doomsday', 'Avengers: Endgame', 'The Incredibles',
        'Avengers: Infinity War', 'Soul', 'Toy Story 5', 'Onward'
    )
), cinema_ranked AS (
    SELECT cinema_id, ROW_NUMBER() OVER (ORDER BY cinema_name) AS cinema_no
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
    UNION ALL SELECT DATE '2026-12-19', 5
    UNION ALL SELECT DATE '2026-12-20', 6
), times AS (
    SELECT TIME '12:00' AS show_time
    UNION ALL SELECT TIME '19:00'
), copies AS (
    SELECT 0 AS copy_shift UNION ALL SELECT 1
), schedule AS (
    SELECT f.film_id, f.title,
           ((f.film_no * 2 - 2 + cp.copy_shift
             + (d.day_no - 1) * 11) % 28) + 1 AS cinema_no,
           d.show_date, t.show_time
    FROM film_ranked f
    CROSS JOIN days d
    CROSS JOIN times t
    CROSS JOIN copies cp
    WHERE (f.title = 'Avengers: Doomsday'
           AND d.show_date IN (DATE '2026-12-19', DATE '2026-12-20'))
       OR (f.title <> 'Avengers: Doomsday'
           AND d.day_no BETWEEN 1 AND 4)
)
INSERT INTO screenings (film_id, auditorium_id, starts_at, ticket_price)
SELECT s.film_id, a.auditorium_id,
       (s.show_date + s.show_time) AT TIME ZONE 'Europe/Istanbul',
       145.00 + ((s.cinema_no % 3) * 5.00)
FROM schedule s
JOIN cinema_ranked c ON c.cinema_no = s.cinema_no
JOIN auditoriums a ON a.cinema_id = c.cinema_id
                   AND a.auditorium_name = 'Salon 1'
ON CONFLICT (auditorium_id, starts_at) DO NOTHING;
