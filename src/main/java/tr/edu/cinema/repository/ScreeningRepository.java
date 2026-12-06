package tr.edu.cinema.repository;

import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.Screening;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class ScreeningRepository {

    public List<Screening> findUpcoming() throws SQLException {
        String sql = """
                SELECT
                    s.screening_id,
                    f.title AS film_title,
                    c.cinema_name,
                    a.auditorium_name,
                    s.starts_at,
                    s.ticket_price,
                    s.status,
                    (SELECT COUNT(*) FROM seats seat
                     WHERE seat.auditorium_id = a.auditorium_id) AS seat_capacity,
                    (SELECT COUNT(*) FROM seats seat
                     WHERE seat.auditorium_id = a.auditorium_id
                       AND NOT EXISTS (
                           SELECT 1 FROM seat_claims claim
                           WHERE claim.screening_id = s.screening_id
                             AND claim.seat_id = seat.seat_id
                       )) AS available_seats
                FROM screenings s
                JOIN films f ON f.film_id = s.film_id
                JOIN auditoriums a ON a.auditorium_id = s.auditorium_id
                JOIN cinemas c ON c.cinema_id = a.cinema_id
                WHERE s.status = 'SCHEDULED'
                  AND s.starts_at > CURRENT_TIMESTAMP
                ORDER BY s.starts_at
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            ensureFutureScreenings(connection);
            try (ResultSet result = statement.executeQuery()) {
                return readScreenings(result);
            }
        }
    }
    public List<Screening> findUpcomingByFilm(long filmId)
            throws SQLException {
        String sql = """
            SELECT
                s.screening_id,
                f.title AS film_title,
                c.cinema_name,
                a.auditorium_name,
                s.starts_at,
                s.ticket_price,
                s.status,
                (SELECT COUNT(*) FROM seats seat
                 WHERE seat.auditorium_id = a.auditorium_id) AS seat_capacity,
                (SELECT COUNT(*) FROM seats seat
                 WHERE seat.auditorium_id = a.auditorium_id
                   AND NOT EXISTS (
                       SELECT 1 FROM seat_claims claim
                       WHERE claim.screening_id = s.screening_id
                         AND claim.seat_id = seat.seat_id
                   )) AS available_seats
            FROM screenings s
            JOIN films f ON f.film_id = s.film_id
            JOIN auditoriums a ON a.auditorium_id = s.auditorium_id
            JOIN cinemas c ON c.cinema_id = a.cinema_id
            WHERE s.status = 'SCHEDULED'
              AND s.starts_at > CURRENT_TIMESTAMP
              AND f.film_id = ?
            ORDER BY s.starts_at
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            ensureFutureScreenings(connection);

            statement.setLong(1, filmId);

            try (ResultSet result = statement.executeQuery()) {
                return readScreenings(result);
            }
        }
    }

    public List<Screening> searchUpcoming(String searchText)
            throws SQLException {
        String sql = """
                SELECT
                    s.screening_id,
                    f.title AS film_title,
                    c.cinema_name,
                    a.auditorium_name,
                    s.starts_at,
                    s.ticket_price,
                    s.status,
                    (SELECT COUNT(*) FROM seats seat
                     WHERE seat.auditorium_id = a.auditorium_id) AS seat_capacity,
                    (SELECT COUNT(*) FROM seats seat
                     WHERE seat.auditorium_id = a.auditorium_id
                       AND NOT EXISTS (
                           SELECT 1 FROM seat_claims claim
                           WHERE claim.screening_id = s.screening_id
                             AND claim.seat_id = seat.seat_id
                       )) AS available_seats
                FROM screenings s
                JOIN films f ON f.film_id = s.film_id
                JOIN auditoriums a ON a.auditorium_id = s.auditorium_id
                JOIN cinemas c ON c.cinema_id = a.cinema_id
                WHERE s.status = 'SCHEDULED'
                  AND s.starts_at > CURRENT_TIMESTAMP
                  AND (
                      f.title ILIKE ?
                      OR c.cinema_name ILIKE ?
                  )
                ORDER BY s.starts_at
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            ensureFutureScreenings(connection);

            String pattern = "%" + searchText.trim() + "%";
            statement.setString(1, pattern);
            statement.setString(2, pattern);

            try (ResultSet result = statement.executeQuery()) {
                return readScreenings(result);
            }
        }
    }

    private void ensureFutureScreenings(Connection connection)
            throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CALL ensure_upcoming_screenings()");
        }
    }

    private List<Screening> readScreenings(ResultSet result)
            throws SQLException {
        List<Screening> screenings = new ArrayList<>();

        while (result.next()) {
            screenings.add(new Screening(
                    result.getLong("screening_id"),
                    result.getString("film_title"),
                    result.getString("cinema_name"),
                    result.getString("auditorium_name"),
                    result.getObject(
                            "starts_at",
                            OffsetDateTime.class
                    ),
                    result.getBigDecimal("ticket_price"),
                    result.getString("status"),
                    result.getInt("seat_capacity"),
                    result.getInt("available_seats")
            ));
        }

        return screenings;
    }
}
