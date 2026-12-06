package tr.edu.cinema.model;

import java.math.BigDecimal;

public record PopularFilm(String title, long ticketCount, BigDecimal revenue) {
}
