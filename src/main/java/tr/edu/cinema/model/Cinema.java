package tr.edu.cinema.model;

public record Cinema(
        long cinemaId,
        String cinemaName,
        String address,
        String city,
        String phone
) {
}