package tr.edu.cinema.repository;

import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.DailySales;
import tr.edu.cinema.model.OccupancySummary;
import tr.edu.cinema.model.PopularFilm;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReportRepository {

    public List<DailySales> findDailySales() throws SQLException {
        String sql = """
                WITH days AS (
                    SELECT generate_series(
                        ((CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Istanbul')::date
                            - 6)::timestamp,
                        (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Istanbul')::date
                            ::timestamp,
                        INTERVAL '1 day'
                    )::date AS report_date
                )
                SELECT d.report_date,
                       COUNT(rs.seat_id) AS ticket_count,
                       COALESCE(SUM(r.unit_ticket_price), 0) AS revenue
                FROM days d
                LEFT JOIN reservations r
                  ON r.status = 'CONFIRMED'
                 AND (r.created_at AT TIME ZONE 'Europe/Istanbul')::date
                     = d.report_date
                LEFT JOIN reservation_seats rs
                  ON rs.reservation_id = r.reservation_id
                GROUP BY d.report_date
                ORDER BY d.report_date
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<DailySales> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new DailySales(
                        result.getObject("report_date", LocalDate.class),
                        result.getLong("ticket_count"),
                        result.getBigDecimal("revenue")));
            }
            return rows;
        }
    }

    public List<PopularFilm> findPopularFilms() throws SQLException {
        String sql = """
                SELECT f.title,
                       COUNT(rs.seat_id) AS ticket_count,
                       COALESCE(SUM(r.unit_ticket_price), 0) AS revenue
                FROM films f
                JOIN screenings sc ON sc.film_id = f.film_id
                JOIN reservations r ON r.screening_id = sc.screening_id
                JOIN reservation_seats rs
                  ON rs.reservation_id = r.reservation_id
                WHERE r.status = 'CONFIRMED'
                GROUP BY f.film_id, f.title
                ORDER BY ticket_count DESC, revenue DESC, f.title
                LIMIT 10
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<PopularFilm> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new PopularFilm(result.getString("title"),
                        result.getLong("ticket_count"),
                        result.getBigDecimal("revenue")));
            }
            return rows;
        }
    }

    public OccupancySummary findUpcomingOccupancy() throws SQLException {
        String sql = """
                WITH seat_totals AS (
                    SELECT sc.screening_id,
                           COUNT(s.seat_id) AS seat_count,
                           COUNT(claim.seat_id) AS reserved_count
                    FROM screenings sc
                    JOIN seats s ON s.auditorium_id = sc.auditorium_id
                    LEFT JOIN seat_claims claim
                      ON claim.screening_id = sc.screening_id
                     AND claim.seat_id = s.seat_id
                    WHERE sc.status = 'SCHEDULED'
                      AND sc.starts_at > CURRENT_TIMESTAMP
                      AND sc.starts_at < CURRENT_TIMESTAMP + INTERVAL '10 days'
                    GROUP BY sc.screening_id
                )
                SELECT COUNT(*) AS upcoming_screenings,
                       COALESCE(SUM(seat_count), 0) AS total_seats,
                       COALESCE(SUM(reserved_count), 0) AS reserved_seats
                FROM seat_totals
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return new OccupancySummary(
                    result.getLong("upcoming_screenings"),
                    result.getLong("total_seats"),
                    result.getLong("reserved_seats"));
        }
    }
}
