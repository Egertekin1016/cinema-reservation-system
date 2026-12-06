package tr.edu.cinema.repository;

import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.Genre;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class GenreRepository {

    public List<Genre> findAll() throws SQLException {
        String sql = """
                SELECT genre_id, genre_name
                FROM genres
                ORDER BY genre_name
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            return readGenres(result);
        }
    }

    public List<Genre> searchByName(String searchText)
            throws SQLException {
        String sql = """
                SELECT genre_id, genre_name
                FROM genres
                WHERE genre_name ILIKE ?
                ORDER BY genre_name
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, "%" + searchText.trim() + "%");

            try (ResultSet result = statement.executeQuery()) {
                return readGenres(result);
            }
        }
    }

    public void insert(Genre genre) throws SQLException {
        String sql = """
                INSERT INTO genres (genre_name)
                VALUES (?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, genre.genreName().trim());
            statement.executeUpdate();
        }
    }

    public void update(Genre genre) throws SQLException {
        String sql = """
                UPDATE genres
                SET genre_name = ?
                WHERE genre_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, genre.genreName().trim());
            statement.setLong(2, genre.genreId());

            int updatedRows = statement.executeUpdate();

            if (updatedRows == 0) {
                throw new SQLException("Güncellenecek tür bulunamadı.");
            }
        }
    }

    public void deleteById(long genreId) throws SQLException {
        String sql = "DELETE FROM genres WHERE genre_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, genreId);

            int deletedRows = statement.executeUpdate();

            if (deletedRows == 0) {
                throw new SQLException("Silinecek tür bulunamadı.");
            }
        }
    }

    private List<Genre> readGenres(ResultSet result)
            throws SQLException {
        List<Genre> genres = new ArrayList<>();

        while (result.next()) {
            genres.add(new Genre(
                    result.getLong("genre_id"),
                    result.getString("genre_name")
            ));
        }

        return genres;
    }
}