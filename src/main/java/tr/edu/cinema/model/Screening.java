package tr.edu.cinema.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Screening(
        long screeningId,
        String filmTitle,
        String cinemaName,
        String auditoriumName,
        OffsetDateTime startsAt,
        BigDecimal ticketPrice,
        String status,
        int seatCapacity,
        int availableSeats
) {
    public Screening(
            long screeningId,
            String filmTitle,
            String cinemaName,
            String auditoriumName,
            OffsetDateTime startsAt,
            BigDecimal ticketPrice,
            String status
    ) {
        this(screeningId, filmTitle, cinemaName, auditoriumName, startsAt,
                ticketPrice, status, 0, 0);
    }
}
