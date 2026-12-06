package tr.edu.cinema.service;

import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.ReservationSummary;
import tr.edu.cinema.model.SeatOption;
import tr.edu.cinema.model.SeatMapSeat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ReservationService {

    public List<SeatMapSeat> findSeatMap(long screeningId)
            throws SQLException {
        String sql = """
            SELECT
                s.seat_id,
                s.row_label,
                s.seat_number,
                s.is_accessible,
                NOT EXISTS (
                    SELECT 1
                    FROM seat_claims claim
                    WHERE claim.screening_id = sc.screening_id
                      AND claim.seat_id = s.seat_id
                ) AS is_available
            FROM screenings sc
            JOIN seats s
              ON s.auditorium_id = sc.auditorium_id
            WHERE sc.screening_id = ?
              AND sc.status = 'SCHEDULED'
              AND sc.starts_at > CURRENT_TIMESTAMP
            ORDER BY s.row_label, s.seat_number
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, screeningId);

            try (ResultSet result = statement.executeQuery()) {
                List<SeatMapSeat> seats = new ArrayList<>();

                while (result.next()) {
                    seats.add(new SeatMapSeat(
                            result.getLong("seat_id"),
                            result.getString("row_label"),
                            result.getInt("seat_number"),
                            result.getBoolean("is_accessible"),
                            result.getBoolean("is_available")
                    ));
                }

                return seats;
            }
        }
    }

    public List<SeatOption> findAvailableSeats(long screeningId)
            throws SQLException {
        String sql = """
                SELECT
                    s.seat_id,
                    s.row_label,
                    s.seat_number,
                    s.is_accessible
                FROM screenings sc
                JOIN seats s
                  ON s.auditorium_id = sc.auditorium_id
                WHERE sc.screening_id = ?
                  AND sc.status = 'SCHEDULED'
                  AND sc.starts_at > CURRENT_TIMESTAMP
                  AND NOT EXISTS (
                      SELECT 1
                      FROM seat_claims claim
                      WHERE claim.screening_id = sc.screening_id
                        AND claim.seat_id = s.seat_id
                  )
                ORDER BY s.row_label, s.seat_number
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, screeningId);

            try (ResultSet result = statement.executeQuery()) {
                List<SeatOption> seats = new ArrayList<>();

                while (result.next()) {
                    seats.add(new SeatOption(
                            result.getLong("seat_id"),
                            result.getString("row_label"),
                            result.getInt("seat_number"),
                            result.getBoolean("is_accessible")
                    ));
                }

                return seats;
            }
        }
    }

    public long reserveSeats(
            long userId,
            long screeningId,
            List<Long> seatIds
    ) throws SQLException {
        String sql = "CALL reserve_seats(?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, userId);
            statement.setLong(2, screeningId);

            Long[] seatArray = seatIds.toArray(Long[]::new);
            statement.setArray(
                    3,
                    connection.createArrayOf("bigint", seatArray)
            );

            statement.setNull(4, Types.BIGINT);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException(
                            "Rezervasyon prosedürü bir numara döndürmedi."
                    );
                }

                return result.getLong(1);
            }
        }
    }

    public List<ReservationSummary> findReservations(
            long userId,
            boolean includeAll
    ) throws SQLException {
        String sql = """
                SELECT
                    r.reservation_id,
                    f.title AS film_title,
                    c.cinema_name,
                    a.auditorium_name,
                    sc.starts_at,
                    COALESCE(
                        STRING_AGG(
                            s.row_label || s.seat_number,
                            ', '
                            ORDER BY s.row_label, s.seat_number
                        ),
                        '—'
                    ) AS seat_labels,
                    r.status,
                    r.unit_ticket_price * COUNT(rs.seat_id) AS total_price
                FROM reservations r
                JOIN screenings sc
                  ON sc.screening_id = r.screening_id
                JOIN films f
                  ON f.film_id = sc.film_id
                JOIN auditoriums a
                  ON a.auditorium_id = sc.auditorium_id
                JOIN cinemas c
                  ON c.cinema_id = a.cinema_id
                LEFT JOIN reservation_seats rs
                  ON rs.reservation_id = r.reservation_id
                LEFT JOIN seats s
                  ON s.seat_id = rs.seat_id
                WHERE (? OR r.user_id = ?)
                GROUP BY
                    r.reservation_id,
                    f.title,
                    c.cinema_name,
                    a.auditorium_name,
                    sc.starts_at,
                    r.status,
                    r.unit_ticket_price,
                    r.created_at
                ORDER BY r.created_at DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setBoolean(1, includeAll);
            statement.setLong(2, userId);

            try (ResultSet result = statement.executeQuery()) {
                List<ReservationSummary> reservations =
                        new ArrayList<>();

                while (result.next()) {
                    reservations.add(new ReservationSummary(
                            result.getLong("reservation_id"),
                            result.getString("film_title"),
                            result.getString("cinema_name"),
                            result.getString("auditorium_name"),
                            result.getObject(
                                    "starts_at",
                                    java.time.OffsetDateTime.class
                            ),
                            result.getString("seat_labels"),
                            result.getString("status"),
                            result.getBigDecimal("total_price")
                    ));
                }

                return reservations;
            }
        }
    }

    public void cancelReservation(
            long reservationId,
            long userId,
            boolean canCancelAny
    ) throws SQLException {
        String sql = """
                UPDATE reservations
                SET status = 'CANCELLED',
                    cancelled_at = CURRENT_TIMESTAMP
                WHERE reservation_id = ?
                  AND status = 'CONFIRMED'
                  AND (? OR user_id = ?)
                  AND EXISTS (
                      SELECT 1
                      FROM screenings sc
                      WHERE sc.screening_id = reservations.screening_id
                        AND sc.starts_at > CURRENT_TIMESTAMP
                            + INTERVAL '1 hour'
                  )
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, reservationId);
            statement.setBoolean(2, canCancelAny);
            statement.setLong(3, userId);

            int updatedRows = statement.executeUpdate();

            if (updatedRows == 0) {
                throw new SQLException(
                        "Rezervasyon bulunamadı, iptal yetkin yok veya " +
                                "seans başlamasına bir saatten az kaldı."
                );
            }
        }
    }
}
