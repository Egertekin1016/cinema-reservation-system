package tr.edu.cinema.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ReservationSummary(
        long reservationId,
        String filmTitle,
        String cinemaName,
        String auditoriumName,
        OffsetDateTime startsAt,
        String seatLabels,
        String status,
        BigDecimal totalPrice
) {
}