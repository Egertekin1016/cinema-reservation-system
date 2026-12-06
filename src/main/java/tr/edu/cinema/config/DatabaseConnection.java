package tr.edu.cinema.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {

    private static final String URL =
            System.getenv().getOrDefault(
                    "DB_URL",
                    "jdbc:postgresql://localhost:5432/cinema_reservation"
            );

    private static final String USER =
            System.getenv().getOrDefault("DB_USER", "postgres");

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String password = System.getenv("DB_PASSWORD");

        if (password == null || password.isBlank()) {
            throw new SQLException(
                    "DB_PASSWORD ortam değişkeni IntelliJ'de ayarlanmamış."
            );
        }

        return DriverManager.getConnection(URL, USER, password);
    }
}