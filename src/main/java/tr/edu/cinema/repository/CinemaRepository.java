package tr.edu.cinema.repository;

import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.Cinema;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CinemaRepository {

    public List<Cinema> findAll() throws SQLException {
        String sql = """
                SELECT cinema_id, cinema_name, address, city, phone
                FROM cinemas
                ORDER BY cinema_name
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            return readCinemas(result);
        }
    }

    public List<Cinema> search(String searchText) throws SQLException {
        String sql = """
                SELECT cinema_id, cinema_name, address, city, phone
                FROM cinemas
                WHERE cinema_name ILIKE ?
                   OR city ILIKE ?
                ORDER BY cinema_name
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            String pattern = "%" + searchText.trim() + "%";
            statement.setString(1, pattern);
            statement.setString(2, pattern);

            try (ResultSet result = statement.executeQuery()) {
                return readCinemas(result);
            }
        }
    }

    public void insert(Cinema cinema) throws SQLException {
        String sql = """
                INSERT INTO cinemas (cinema_name, address, city, phone)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, cinema.cinemaName().trim());
            statement.setString(2, cinema.address().trim());
            statement.setString(3, cinema.city().trim());
            statement.setString(4, cinema.phone().trim());
            statement.executeUpdate();
        }
    }

    public void update(Cinema cinema) throws SQLException {
        String sql = """
                UPDATE cinemas
                SET cinema_name = ?,
                    address = ?,
                    city = ?,
                    phone = ?
                WHERE cinema_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, cinema.cinemaName().trim());
            statement.setString(2, cinema.address().trim());
            statement.setString(3, cinema.city().trim());
            statement.setString(4, cinema.phone().trim());
            statement.setLong(5, cinema.cinemaId());

            int updatedRows = statement.executeUpdate();

            if (updatedRows == 0) {
                throw new SQLException("Güncellenecek sinema bulunamadı.");
            }
        }
    }

    public void deleteById(long cinemaId) throws SQLException {
        String sql = "DELETE FROM cinemas WHERE cinema_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, cinemaId);

            int deletedRows = statement.executeUpdate();

            if (deletedRows == 0) {
                throw new SQLException("Silinecek sinema bulunamadı.");
            }
        }
    }

    private List<Cinema> readCinemas(ResultSet result)
            throws SQLException {
        List<Cinema> cinemas = new ArrayList<>();

        while (result.next()) {
            cinemas.add(new Cinema(
                    result.getLong("cinema_id"),
                    result.getString("cinema_name"),
                    result.getString("address"),
                    result.getString("city"),
                    result.getString("phone")
            ));
        }

        return cinemas;
    }
}