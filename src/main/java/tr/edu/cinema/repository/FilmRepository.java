package tr.edu.cinema.repository;

import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.Film;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class FilmRepository {

    public List<Film> findAll() throws SQLException {
        String sql = """
                SELECT film_id, title, synopsis, duration_minutes,
                       age_rating, release_date, is_active, poster_path
                FROM films
                ORDER BY title
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            return readFilms(result);
        }
    }

    public List<Film> searchByTitle(String searchText) throws SQLException {
        String sql = """
                SELECT film_id, title, synopsis, duration_minutes,
                       age_rating, release_date, is_active, poster_path
                FROM films
                WHERE title ILIKE ?
                ORDER BY title
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, "%" + searchText.trim() + "%");

            try (ResultSet result = statement.executeQuery()) {
                return readFilms(result);
            }
        }
    }

    private List<Film> readFilms(ResultSet result) throws SQLException {
        List<Film> films = new ArrayList<>();

        while (result.next()) {
            Date sqlDate = result.getDate("release_date");

            Film film = new Film(
                    result.getLong("film_id"),
                    result.getString("title"),
                    result.getString("synopsis"),
                    result.getInt("duration_minutes"),
                    result.getString("age_rating"),
                    sqlDate == null ? null : sqlDate.toLocalDate(),
                    result.getBoolean("is_active"),
                    result.getString("poster_path")
            );

            films.add(film);
        }

        return films;
    }

    public void insert(Film film) throws SQLException {
        String sql = """
                INSERT INTO films (
                    title,
                    synopsis,
                    duration_minutes,
                    age_rating,
                    release_date,
                    is_active,
                    poster_path
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, film.title());
            statement.setString(2, film.synopsis());
            statement.setInt(3, film.durationMinutes());
            statement.setString(4, film.ageRating());

            if (film.releaseDate() == null) {
                statement.setNull(5, Types.DATE);
            } else {
                statement.setDate(5, Date.valueOf(film.releaseDate()));
            }

            statement.setBoolean(6, film.active());
            statement.setString(7, film.posterPath());
            statement.executeUpdate();
        }
    }

    public void update(Film film) throws SQLException {
        String sql = """
                UPDATE films
                SET title = ?,
                    synopsis = ?,
                    duration_minutes = ?,
                    age_rating = ?,
                    release_date = ?,
                    is_active = ?,
                    poster_path = ?
                WHERE film_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, film.title());
            statement.setString(2, film.synopsis());
            statement.setInt(3, film.durationMinutes());
            statement.setString(4, film.ageRating());

            if (film.releaseDate() == null) {
                statement.setNull(5, Types.DATE);
            } else {
                statement.setDate(5, Date.valueOf(film.releaseDate()));
            }

            statement.setBoolean(6, film.active());
            statement.setString(7, film.posterPath());
            statement.setLong(8, film.filmId());

            int updatedRows = statement.executeUpdate();

            if (updatedRows == 0) {
                throw new SQLException("Güncellenecek film bulunamadı.");
            }
        }
    }

    public void deleteById(long filmId) throws SQLException {
        String sql = "DELETE FROM films WHERE film_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, filmId);

            int deletedRows = statement.executeUpdate();

            if (deletedRows == 0) {
                throw new SQLException("Silinecek film bulunamadı.");
            }
        }
    }
}