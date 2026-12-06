package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.service.AuthService;

public class LoginView extends HBox {

    public LoginView() {
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );

        getStyleClass().add("cinema-page");
        setPrefSize(1000, 640);
        setSpacing(0);

        VBox brandPanel = new VBox(22);
        brandPanel.getStyleClass().add("login-brand-panel");
        brandPanel.setPrefWidth(390);
        brandPanel.setPadding(new Insets(48));
        brandPanel.setAlignment(Pos.CENTER_LEFT);

        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Label headline = new Label("Filmini seç.\nYerini ayır.");
        headline.setStyle(
                "-fx-text-fill: #f5f5ef; -fx-font-size: 38px; " +
                        "-fx-font-weight: bold;"
        );

        Label description = new Label(
                "Seanslardan sana uygun olanı seç, en iyi koltuğu al " +
                        "ve sinema planını kolayca yönet."
        );
        description.setWrapText(true);
        description.getStyleClass().add("cinema-subtitle");

        Label badge = new Label("SİNEMA YÖNETİM PLATFORMU");
        badge.getStyleClass().add("cinema-badge");

        brandPanel.getChildren().addAll(
                brand,
                headline,
                description,
                badge
        );

        VBox form = new VBox(14);
        form.setMaxWidth(380);
        form.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Tekrar hoş geldin");
        title.getStyleClass().add("cinema-heading");

        Label subtitle = new Label("Hesabına giriş yaparak devam et.");
        subtitle.getStyleClass().add("cinema-subtitle");

        Label emailLabel = new Label("E-POSTA");
        emailLabel.getStyleClass().add("cinema-field-label");

        TextField emailField = new TextField();
        emailField.setPromptText("ornek@eposta.com");
        emailField.setPrefHeight(44);
        emailField.getStyleClass().add("cinema-text-field");

        Label passwordLabel = new Label("ŞİFRE");
        passwordLabel.getStyleClass().add("cinema-field-label");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Şifreni gir");
        passwordField.setPrefHeight(44);
        passwordField.getStyleClass().add("cinema-password-field");

        TextField visiblePasswordField = new TextField();
        visiblePasswordField.setPromptText("Şifreni gir");
        visiblePasswordField.setPrefHeight(44);
        visiblePasswordField.getStyleClass().add("cinema-password-field");
        visiblePasswordField.textProperty().bindBidirectional(
                passwordField.textProperty()
        );
        visiblePasswordField.setVisible(false);
        visiblePasswordField.setManaged(false);

        StackPane passwordContainer = new StackPane(
                passwordField,
                visiblePasswordField
        );
        HBox.setHgrow(passwordContainer, Priority.ALWAYS);

        Button togglePasswordButton = new Button("Göster");
        togglePasswordButton.getStyleClass().add(
                "cinema-secondary-button"
        );
        togglePasswordButton.setPrefHeight(44);
        togglePasswordButton.setMinWidth(78);
        togglePasswordButton.setOnAction(event -> {
            boolean showPassword = !visiblePasswordField.isVisible();

            visiblePasswordField.setVisible(showPassword);
            visiblePasswordField.setManaged(showPassword);
            passwordField.setVisible(!showPassword);
            passwordField.setManaged(!showPassword);

            if (showPassword) {
                togglePasswordButton.setText("Gizle");
                visiblePasswordField.positionCaret(
                        visiblePasswordField.getText().length()
                );
                visiblePasswordField.requestFocus();
            } else {
                togglePasswordButton.setText("Göster");
                passwordField.positionCaret(
                        passwordField.getText().length()
                );
                passwordField.requestFocus();
            }
        });

        HBox passwordRow = new HBox(
                8,
                passwordContainer,
                togglePasswordButton
        );
        passwordRow.setAlignment(Pos.CENTER_LEFT);

        Button loginButton = new Button("Giriş yap");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(46);
        loginButton.getStyleClass().add("cinema-primary-button");
        loginButton.setDefaultButton(true);

        loginButton.setOnAction(event -> {
            String email = emailField.getText().trim();
            String password = passwordField.getText();

            if (email.isBlank() || password.isBlank()) {
                new Alert(
                        Alert.AlertType.WARNING,
                        "E-posta ve şifre alanlarını doldur."
                ).showAndWait();
                return;
            }

            try {
                var result = new AuthService().login(email, password);

                if (result.isPresent()) {
                    var user = result.get();

                    Stage stage = (Stage) getScene().getWindow();
                    if ("CUSTOMER".equals(user.roleName())) {
                        stage.setTitle("Sinema - Film kataloğu");
                        stage.setScene(new Scene(
                                new FilmCatalogView(user),
                                1100,
                                760
                        ));
                    } else {
                        stage.setTitle("Sinema - " + user.roleName());
                        stage.setScene(new Scene(
                                new DashboardView(user),
                                1100,
                                760
                        ));
                    }
                } else {
                    new Alert(
                            Alert.AlertType.ERROR,
                            "E-posta veya şifre hatalı."
                    ).showAndWait();
                }
            } catch (Exception ex) {
                new Alert(
                        Alert.AlertType.ERROR,
                        "Giriş sırasında veritabanı hatası: "
                                + ex.getMessage()
                ).showAndWait();
            }
        });

        Button registerButton = new Button("Yeni hesap oluştur");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setPrefHeight(42);
        registerButton.getStyleClass().add("cinema-secondary-button");
        registerButton.setOnAction(event -> openRegistration());

        emailField.setOnAction(event -> loginButton.fire());
        passwordField.setOnAction(event -> loginButton.fire());
        visiblePasswordField.setOnAction(event -> loginButton.fire());

        Label note = new Label(
                " "
        );
        note.setWrapText(true);
        note.getStyleClass().add("cinema-subtitle");

        form.getChildren().addAll(
                title,
                subtitle,
                new Region(),
                emailLabel,
                emailField,
                passwordLabel,
                passwordRow,
                loginButton,
                registerButton,
                note
        );

        HBox formPanel = new HBox(form);
        formPanel.getStyleClass().add("login-form-panel");
        formPanel.setAlignment(Pos.CENTER);
        formPanel.setPadding(new Insets(40));
        HBox.setHgrow(formPanel, Priority.ALWAYS);

        getChildren().addAll(brandPanel, formPanel);
    }

    private void openRegistration() {
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle("Sinema - Yeni hesap oluştur");
        stage.setScene(new Scene(new RegistrationView(), 1100, 760));
    }
}
