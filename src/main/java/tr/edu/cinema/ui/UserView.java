package tr.edu.cinema.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.config.DatabaseConnection;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.service.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class UserView extends BorderPane {

    private final AppUser currentUser;

    private final ObservableList<UserRow> allUsers =
            FXCollections.observableArrayList();

    private final FilteredList<UserRow> filteredUsers =
            new FilteredList<>(allUsers);

    private final TableView<UserRow> table = new TableView<>();
    private final TextField searchField = new TextField();
    private final Label message = new Label();

    private final Label totalCount = new Label("0");
    private final Label activeCount = new Label("0");
    private final Label inactiveCount = new Label("0");

    public UserView(AppUser currentUser) {
        this.currentUser = currentUser;

        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        table.setItems(filteredUsers);

        setTop(createHeader());
        setCenter(createMainContent());

        configureTable();
        loadUsers();
    }

    private VBox createHeader() {
        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Label account = new Label(
                currentUser.fullName()
                        + "  ·  "
                        + currentUser.roleName()
        );
        account.getStyleClass().add("cinema-subtitle");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button backButton = new Button("Kontrol paneli");
        backButton.getStyleClass().add("cinema-secondary-button");
        backButton.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - Kontrol paneli");
            stage.setScene(new Scene(
                    new DashboardView(currentUser),
                    1100,
                    760
            ));
        });

        HBox topBar = new HBox(16, brand, account, spacer, backButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 18, 0));

        Label eyebrow = new Label("CINEMA  /  YÖNETİM");
        eyebrow.getStyleClass().add("cinema-brand");

        Label title = new Label("Kullanıcı yönetimi");
        title.getStyleClass().add("cinema-heading");

        Label subtitle = new Label(
                "Hesapları, kullanıcı rollerini ve erişim durumlarını yönet."
        );
        subtitle.getStyleClass().add("cinema-subtitle");

        VBox intro = new VBox(8, eyebrow, title, subtitle);
        intro.setPadding(new Insets(20, 0, 20, 0));

        return new VBox(8, topBar, intro);
    }

    private VBox createMainContent() {
        HBox summaryCards = new HBox(
                14,
                createSummaryCard(
                        "TOPLAM KULLANICI",
                        totalCount,
                        "#27301c"
                ),
                createSummaryCard(
                        "AKTİF HESAP",
                        activeCount,
                        "#263523"
                ),
                createSummaryCard(
                        "PASİF HESAP",
                        inactiveCount,
                        "#302a22"
                )
        );
        summaryCards.setAlignment(Pos.CENTER_LEFT);

        searchField.setPromptText("Ad, e-posta veya role göre ara...");
        searchField.setPrefHeight(42);
        searchField.getStyleClass().add("cinema-text-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> applySearchFilter()
        );

        Button addButton = new Button("+ Kullanıcı ekle");
        addButton.getStyleClass().add("cinema-primary-button");
        addButton.setOnAction(event -> showUserDialog(null));

        Button editButton = new Button("Düzenle");
        editButton.getStyleClass().add("cinema-secondary-button");
        editButton.setOnAction(event -> {
            UserRow selected = table.getSelectionModel().getSelectedItem();

            if (selected == null) {
                showMessage(
                        Alert.AlertType.WARNING,
                        "Düzenlemek için önce tablodan bir kullanıcı seç."
                );
                return;
            }

            showUserDialog(selected);
        });

        Button deleteButton = new Button("Sil");
        deleteButton.getStyleClass().add("cinema-secondary-button");
        deleteButton.setStyle(
                "-fx-text-fill: #ffd1c8;" +
                        "-fx-border-color: #79453e;"
        );
        deleteButton.setOnAction(event -> deleteSelectedUser());

        Button refreshButton = new Button("Yenile");
        refreshButton.getStyleClass().add("cinema-secondary-button");
        refreshButton.setOnAction(event -> {
            searchField.clear();
            loadUsers();
        });

        HBox toolbar = new HBox(
                10,
                searchField,
                addButton,
                editButton,
                deleteButton,
                refreshButton
        );
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox toolbarCard = new VBox(toolbar);
        toolbarCard.setPadding(new Insets(16));
        toolbarCard.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );

        Label tableTitle = new Label("Sistem hesapları");
        tableTitle.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #f5f5f0;"
        );

        Label tableHint = new Label(
                "Bir kullanıcıyı seçerek bilgilerini ve rolünü düzenleyebilirsin."
        );
        tableHint.getStyleClass().add("cinema-subtitle");

        VBox tableHeading = new VBox(5, tableTitle, tableHint);

        VBox tableCard = new VBox(14, tableHeading, table);
        tableCard.setPadding(new Insets(18));
        tableCard.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        message.getStyleClass().add("cinema-status");

        VBox content = new VBox(
                16,
                summaryCards,
                toolbarCard,
                tableCard,
                message
        );
        VBox.setVgrow(tableCard, Priority.ALWAYS);
        return content;
    }

    private VBox createSummaryCard(
            String title,
            Label value,
            String backgroundColor
    ) {
        Label titleLabel = new Label(title);
        titleLabel.setStyle(
                "-fx-font-size: 11px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #aeb5a8;"
        );

        value.setStyle(
                "-fx-font-size: 28px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #b1c92b;"
        );

        VBox card = new VBox(8, titleLabel, value);
        card.setPadding(new Insets(16, 20, 16, 20));
        card.setMinWidth(190);
        card.setStyle(
                "-fx-background-color: " + backgroundColor + ";" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );

        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private void configureTable() {
        TableColumn<UserRow, String> nameColumn =
                new TableColumn<>("Ad soyad");
        nameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().fullName()
                )
        );

        TableColumn<UserRow, String> emailColumn =
                new TableColumn<>("E-posta");
        emailColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().email()
                )
        );

        TableColumn<UserRow, String> roleColumn =
                new TableColumn<>("Rol");
        roleColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().roleName()
                )
        );

        TableColumn<UserRow, String> statusColumn =
                new TableColumn<>("Hesap durumu");
        statusColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().active() ? "Aktif" : "Pasif"
                )
        );

        table.getColumns().addAll(
                nameColumn,
                emailColumn,
                roleColumn,
                statusColumn
        );
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        table.setFixedCellSize(48);
        table.setMinHeight(260);

        Label emptyLabel = new Label(
                "Bu aramada gösterilecek kullanıcı bulunamadı."
        );
        emptyLabel.getStyleClass().add("cinema-subtitle");
        table.setPlaceholder(emptyLabel);

        table.getStyleClass().add("cinema-table");
        table.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-control-inner-background: #202321;" +
                        "-fx-control-inner-background-alt: #252925;" +
                        "-fx-table-cell-border-color: #353a34;" +
                        "-fx-table-header-border-color: #353a34;" +
                        "-fx-text-background-color: #f1f3eb;" +
                        "-fx-selection-bar: #46551b;" +
                        "-fx-selection-bar-non-focused: #39451b;"
        );
    }

    private void applySearchFilter() {
        String searchText = searchField.getText();

        if (searchText == null || searchText.isBlank()) {
            filteredUsers.setPredicate(user -> true);
            return;
        }

        String query = searchText.trim().toLowerCase(Locale.ROOT);

        filteredUsers.setPredicate(user ->
                user.fullName().toLowerCase(Locale.ROOT).contains(query)
                        || user.email().toLowerCase(Locale.ROOT)
                        .contains(query)
                        || user.roleName().toLowerCase(Locale.ROOT)
                        .contains(query)
                        || (user.active() ? "aktif" : "pasif")
                        .contains(query)
        );
    }

    private void loadUsers() {
        List<UserRow> users = new ArrayList<>();

        String sql = """
                SELECT u.user_id, u.full_name, u.email, u.role_id,
                       r.role_name, u.is_active
                FROM app_users u
                JOIN roles r ON r.role_id = u.role_id
                ORDER BY u.user_id
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                users.add(new UserRow(
                        result.getLong("user_id"),
                        result.getString("full_name"),
                        result.getString("email"),
                        result.getLong("role_id"),
                        result.getString("role_name"),
                        result.getBoolean("is_active")
                ));
            }

            allUsers.setAll(users);
            updateSummary();
            message.setText(users.size() + " kullanıcı listelendi.");
        } catch (SQLException exception) {
            showMessage(
                    Alert.AlertType.ERROR,
                    "Kullanıcılar yüklenemedi: "
                            + exception.getMessage()
            );
        }
    }

    private void updateSummary() {
        long activeUsers = allUsers.stream()
                .filter(UserRow::active)
                .count();

        totalCount.setText(String.valueOf(allUsers.size()));
        activeCount.setText(String.valueOf(activeUsers));
        inactiveCount.setText(
                String.valueOf(allUsers.size() - activeUsers)
        );
    }

    private void showUserDialog(UserRow existingUser) {
        boolean isNewUser = existingUser == null;

        TextField nameField = new TextField(
                isNewUser ? "" : existingUser.fullName()
        );

        TextField emailField = new TextField(
                isNewUser ? "" : existingUser.email()
        );

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("En az 6 karakter");

        CheckBox activeCheckBox = new CheckBox("Kullanıcı aktif");
        activeCheckBox.setSelected(
                isNewUser || existingUser.active()
        );

        ComboBox<RoleOption> roleBox = new ComboBox<>();
        roleBox.setItems(
                FXCollections.observableArrayList(loadRoles())
        );

        if (isNewUser) {
            if (!roleBox.getItems().isEmpty()) {
                roleBox.getSelectionModel().selectFirst();
            }
        } else {
            for (RoleOption role : roleBox.getItems()) {
                if (role.roleId() == existingUser.roleId()) {
                    roleBox.getSelectionModel().select(role);
                    break;
                }
            }
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(
                isNewUser ? "Yeni kullanıcı" : "Kullanıcıyı düzenle"
        );
        dialog.setHeaderText(
                isNewUser
                        ? "Yeni kullanıcı bilgilerini gir."
                        : "Kullanıcı bilgilerini ve rolünü düzenle."
        );
        DialogTheme.apply(dialog);

        ButtonType saveButton = new ButtonType(
                isNewUser
                        ? "Kullanıcı ekle"
                        : "Değişiklikleri kaydet",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(16));

        form.addRow(0, new Label("Ad soyad:"), nameField);
        form.addRow(1, new Label("E-posta:"), emailField);
        form.addRow(2, new Label("Rol:"), roleBox);
        form.addRow(3, new Label("Durum:"), activeCheckBox);

        if (isNewUser) {
            form.addRow(4, new Label("Şifre:"), passwordField);
        }

        dialog.getDialogPane().setContent(form);

        boolean confirmed = dialog.showAndWait()
                .filter(button -> button == saveButton)
                .isPresent();

        if (!confirmed) {
            return;
        }

        String fullName = nameField.getText().trim();
        String email = emailField.getText().trim();
        RoleOption selectedRole = roleBox.getValue();

        if (fullName.isBlank()
                || email.isBlank()
                || selectedRole == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Ad soyad, e-posta ve rol alanlarını doldur."
            );
            return;
        }

        if (isNewUser && passwordField.getText().length() < 6) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Şifre en az 6 karakter olmalı."
            );
            return;
        }

        if (isNewUser) {
            insertUser(
                    fullName,
                    email,
                    passwordField.getText(),
                    selectedRole.roleId(),
                    activeCheckBox.isSelected()
            );
        } else {
            updateUser(
                    existingUser.userId(),
                    fullName,
                    email,
                    selectedRole.roleId(),
                    activeCheckBox.isSelected()
            );
        }
    }

    private List<RoleOption> loadRoles() {
        List<RoleOption> roles = new ArrayList<>();
        String sql = """
                SELECT role_id, role_name
                FROM roles
                ORDER BY role_id
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                roles.add(new RoleOption(
                        result.getLong("role_id"),
                        result.getString("role_name")
                ));
            }
        } catch (SQLException exception) {
            showMessage(
                    Alert.AlertType.ERROR,
                    "Roller yüklenemedi: " + exception.getMessage()
            );
        }

        return roles;
    }

    private void insertUser(
            String fullName,
            String email,
            String password,
            long roleId,
            boolean active
    ) {
        String sql = """
                INSERT INTO app_users
                    (full_name, email, password_hash, role_id, is_active)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, fullName);
            statement.setString(2, email);
            statement.setString(3, PasswordHasher.hash(password));
            statement.setLong(4, roleId);
            statement.setBoolean(5, active);
            statement.executeUpdate();

            loadUsers();
            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Kullanıcı eklendi."
            );
        } catch (SQLException exception) {
            showMessage(
                    Alert.AlertType.ERROR,
                    "Kullanıcı eklenemedi. E-posta daha önce kullanılmış "
                            + "olabilir.\n"
                            + exception.getMessage()
            );
        }
    }

    private void updateUser(
            long userId,
            String fullName,
            String email,
            long roleId,
            boolean active
    ) {
        String sql = """
                UPDATE app_users
                SET full_name = ?,
                    email = ?,
                    role_id = ?,
                    is_active = ?
                WHERE user_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, fullName);
            statement.setString(2, email);
            statement.setLong(3, roleId);
            statement.setBoolean(4, active);
            statement.setLong(5, userId);
            statement.executeUpdate();

            loadUsers();
            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Kullanıcı bilgileri güncellendi."
            );
        } catch (SQLException exception) {
            showMessage(
                    Alert.AlertType.ERROR,
                    "Kullanıcı güncellenemedi. E-posta başka bir kullanıcıda "
                            + "kayıtlı olabilir.\n"
                            + exception.getMessage()
            );
        }
    }

    private void deleteSelectedUser() {
        UserRow selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Silmek için önce tablodan bir kullanıcı seç."
            );
            return;
        }

        if (selected.userId() == currentUser.userId()) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Şu anda giriş yaptığın hesabı silemezsin."
            );
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                selected.fullName() + " silinsin mi?",
                ButtonType.CANCEL,
                ButtonType.OK
        );
        DialogTheme.apply(confirmation);
        confirmation.setHeaderText("Kullanıcı silme onayı");
        confirmation.setContentText(
                "Kullanıcının rezervasyon geçmişi varsa kayıt silinemez."
        );

        confirmation.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> deleteUser(selected));
    }

    private void deleteUser(UserRow user) {
        String sql = "DELETE FROM app_users WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, user.userId());
            statement.executeUpdate();

            loadUsers();
            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Kullanıcı silindi."
            );
        } catch (SQLException exception) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Kullanıcı silinemedi. Rezervasyon geçmişi varsa hesabı "
                            + "silmek yerine pasife alabilirsin.\n"
                            + exception.getMessage()
            );
        }
    }

    private void showMessage(
            Alert.AlertType type,
            String text
    ) {
        if (type == Alert.AlertType.ERROR) {
            message.setText(text);
        }

        Alert alert = new Alert(type);
        alert.setContentText(text);
        DialogTheme.apply(alert);
        alert.showAndWait();
    }

    private record UserRow(
            long userId,
            String fullName,
            String email,
            long roleId,
            String roleName,
            boolean active
    ) {
    }

    private record RoleOption(
            long roleId,
            String roleName
    ) {
        @Override
        public String toString() {
            return roleName;
        }
    }
}