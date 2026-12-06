package tr.edu.cinema.repository;

import tr.edu.cinema.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;

public class FavoriteRepository {

    public Set<Long> findFilmIds(long userId) throws SQLException {
        String sql = """
                SELECT film_id
                FROM customer_favorites
                WHERE user_id = ?
                ORDER BY created_at DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                Set<Long> filmIds = new LinkedHashSet<>();
                while (result.next()) {
                    filmIds.add(result.getLong("film_id"));
                }
                return filmIds;
            }
        }
    }

    public void add(long userId, long filmId) throws SQLException {
        String sql = """
                INSERT INTO customer_favorites (user_id, film_id)
                VALUES (?, ?)
                ON CONFLICT (user_id, film_id) DO NOTHING
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, filmId);
            statement.executeUpdate();
        }
    }

    public void remove(long userId, long filmId) throws SQLException {
        String sql = "DELETE FROM customer_favorites " +
                "WHERE user_id = ? AND film_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, filmId);
            statement.executeUpdate();
        }
    }
}
