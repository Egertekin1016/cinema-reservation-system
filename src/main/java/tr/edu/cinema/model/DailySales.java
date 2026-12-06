package tr.edu.cinema.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySales(LocalDate date, long ticketCount, BigDecimal revenue) {
}
