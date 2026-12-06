package tr.edu.cinema.service;

import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.AppUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Locale;
import java.util.regex.Pattern;

public class AuthService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
    );

    public Optional<AppUser> login(String email, String password)
            throws SQLException {

        String sql = """
                SELECT
                    u.user_id,
                    u.full_name,
                    u.email,
                    u.password_hash,
                    r.role_name
                FROM app_users u
                JOIN roles r ON r.role_id = u.role_id
                WHERE LOWER(u.email) = LOWER(?)
                  AND u.is_active = TRUE
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email.trim());

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }

                String storedHash = result.getString("password_hash");

                if (!PasswordHasher.verify(password, storedHash)) {
                    return Optional.empty();
                }

                AppUser user = new AppUser(
                        result.getLong("user_id"),
                        result.getString("full_name"),
                        result.getString("email"),
                        result.getString("role_name")
                );

                return Optional.of(user);
            }
        }
    }

    public AppUser register(String fullName, String email, String password)
            throws SQLException {
        String normalizedName = fullName == null ? "" : fullName.trim();
        String normalizedEmail = email == null ? ""
                : email.trim().toLowerCase(Locale.ROOT);
        if (normalizedName.length() < 2 || normalizedName.length() > 120) {
            throw new IllegalArgumentException("Ad soyad 2 ile 120 karakter arasında olmalı.");
        }
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()
                || normalizedEmail.length() > 254) {
            throw new IllegalArgumentException("Geçerli bir e-posta adresi gir.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Şifre en az 8 karakter olmalı.");
        }

        String sql = """
                INSERT INTO app_users (full_name, email, password_hash, role_id)
                SELECT ?, ?, ?, role_id
                FROM roles
                WHERE role_name = 'CUSTOMER'
                RETURNING user_id
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizedName);
            statement.setString(2, normalizedEmail);
            statement.setString(3, PasswordHasher.hash(password));
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("CUSTOMER rolü bulunamadı.");
                }
                return new AppUser(result.getLong("user_id"), normalizedName,
                        normalizedEmail, "CUSTOMER");
            }
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                throw new SQLException("Bu e-posta adresiyle bir hesap zaten var.", ex);
            }
            throw ex;
        }
    }
}
