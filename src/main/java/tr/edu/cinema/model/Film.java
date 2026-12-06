package tr.edu.cinema.model;

import java.time.LocalDate;

public record Film(
        long filmId,
        String title,
        String synopsis,
        int durationMinutes,
        String ageRating,
        LocalDate releaseDate,
        boolean active,
        String posterPath
) {
    public Film(
            long filmId,
            String title,
            String synopsis,
            int durationMinutes,
            String ageRating,
            LocalDate releaseDate,
            boolean active
    ) {
        this(
                filmId,
                title,
                synopsis,
                durationMinutes,
                ageRating,
                releaseDate,
                active,
                null
        );
    }
}