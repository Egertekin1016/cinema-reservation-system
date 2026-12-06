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

public class RegistrationView extends HBox {

    public RegistrationView() {
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPrefSize(1100, 760);
        setSpacing(0);

        VBox brandPanel = new VBox(22);
        brandPanel.getStyleClass().add("login-brand-panel");
        brandPanel.setPrefWidth(390);
        brandPanel.setPadding(new Insets(48));
        brandPanel.setAlignment(Pos.CENTER_LEFT);

        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");
        Label headline = new Label("Hikâyene\nyer ayır.");
        headline.getStyleClass().add("registration-headline");
        Label description = new Label(
                "Favori filmlerini keşfet, seansını seç ve sinema keyfini " +
                        "tek bir hesapla kolayca planla."
        );
        description.setWrapText(true);
        description.getStyleClass().add("cinema-subtitle");

        VBox featureCard = new VBox(8);
        featureCard.getStyleClass().add("registration-feature-card");
        Label featureTitle = new Label("SİNEMA DENEYİMİN HAZIR");
        featureTitle.getStyleClass().add("cinema-field-label");
        Label featureDescription = new Label(
                "Film seçimi · Seanslar · Koltuk haritası"
        );
        featureDescription.setWrapText(true);
        featureDescription.getStyleClass().add("registration-feature-text");
        featureCard.getChildren().addAll(featureTitle, featureDescription);
        brandPanel.getChildren().addAll(
                brand, headline, description, featureCard
        );

        TextField fullNameField = new TextField();
        fullNameField.setPromptText("Adın ve soyadın");
        styleInput(fullNameField);

        TextField emailField = new TextField();
        emailField.setPromptText("ornek@eposta.com");
        styleInput(emailField);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("En az 8 karakter");
        styleInput(passwordField);

        TextField visiblePasswordField = new TextField();
        visiblePasswordField.setPromptText("En az 8 karakter");
        styleInput(visiblePasswordField);
        visiblePasswordField.textProperty().bindBidirectional(
                passwordField.textProperty()
        );
        visiblePasswordField.setVisible(false);
        visiblePasswordField.setManaged(false);

        PasswordField confirmationField = new PasswordField();
        confirmationField.setPromptText("Şifreni tekrar gir");
        styleInput(confirmationField);

        TextField visibleConfirmationField = new TextField();
        visibleConfirmationField.setPromptText("Şifreni tekrar gir");
        styleInput(visibleConfirmationField);
        visibleConfirmationField.textProperty().bindBidirectional(
                confirmationField.textProperty()
        );
        visibleConfirmationField.setVisible(false);
        visibleConfirmationField.setManaged(false);

        Button visibilityButton = new Button("Göster");
        visibilityButton.getStyleClass().add("cinema-secondary-button");
        visibilityButton.setMinWidth(82);
        visibilityButton.setPrefHeight(44);
        visibilityButton.setOnAction(event -> {
            boolean show = !visiblePasswordField.isVisible();
            visiblePasswordField.setVisible(show);
            visiblePasswordField.setManaged(show);
            passwordField.setVisible(!show);
            passwordField.setManaged(!show);
            visibleConfirmationField.setVisible(show);
            visibleConfirmationField.setManaged(show);
            confirmationField.setVisible(!show);
            confirmationField.setManaged(!show);
            visibilityButton.setText(show ? "Gizle" : "Göster");
        });

        HBox passwordBox = new HBox(8,
                new StackPane(passwordField, visiblePasswordField),
                visibilityButton);
        passwordBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(passwordBox.getChildren().getFirst(), Priority.ALWAYS);

        VBox form = new VBox(11);
        form.setMaxWidth(430);
        form.setAlignment(Pos.CENTER_LEFT);

        Label eyebrow = new Label("YENİ ÜYELİK");
        eyebrow.getStyleClass().add("cinema-brand");
        Label title = new Label("Hesabını oluştur");
        title.getStyleClass().add("cinema-heading");
        Label subtitle = new Label("Biletlerini ayırmak için birkaç bilgi yeterli.");
        subtitle.getStyleClass().add("cinema-subtitle");

        Button createButton = new Button("Hesap oluştur");
        createButton.setMaxWidth(Double.MAX_VALUE);
        createButton.setPrefHeight(48);
        createButton.getStyleClass().add("cinema-primary-button");
        createButton.setDefaultButton(true);
        createButton.setOnAction(event -> register(
                fullNameField.getText(), emailField.getText(),
                passwordField.getText(), confirmationField.getText()
        ));

        HBox loginPrompt = new HBox(6);
        loginPrompt.setAlignment(Pos.CENTER_LEFT);
        Label existingLabel = new Label("Zaten hesabın var mı?");
        existingLabel.getStyleClass().add("cinema-subtitle");
        Button loginButton = new Button("Giriş yap");
        loginButton.getStyleClass().add("registration-link-button");
        loginButton.setOnAction(event -> showLogin());
        loginPrompt.getChildren().addAll(existingLabel, loginButton);

        form.getChildren().addAll(
                eyebrow,
                title,
                subtitle,
                new Region(),
                fieldLabel("AD SOYAD"), fullNameField,
                fieldLabel("E-POSTA"), emailField,
                fieldLabel("ŞİFRE"), passwordBox,
                fieldLabel("ŞİFRE TEKRARI"),
                new StackPane(confirmationField, visibleConfirmationField),
                createButton,
                loginPrompt
        );

        VBox formPanel = new VBox(form);
        formPanel.getStyleClass().add("login-form-panel");
        formPanel.setAlignment(Pos.CENTER);
        formPanel.setPadding(new Insets(42));
        HBox.setHgrow(formPanel, Priority.ALWAYS);
        getChildren().addAll(brandPanel, formPanel);
    }

    private void register(
            String fullName,
            String email,
            String password,
            String confirmation
    ) {
        if (!password.equals(confirmation)) {
            showMessage(Alert.AlertType.WARNING, "Şifreler aynı değil.");
            return;
        }

        try {
            var user = new AuthService().register(fullName, email, password);
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - Film kataloğu");
            stage.setScene(new Scene(new FilmCatalogView(user), 1100, 760));
        } catch (IllegalArgumentException | java.sql.SQLException ex) {
            showMessage(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    private void showLogin() {
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle("Sinema Film ve Rezervasyon Sistemi");
        stage.setScene(new Scene(new LoginView(), 1000, 640));
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("cinema-field-label");
        return label;
    }

    private void styleInput(TextField field) {
        field.setPrefHeight(44);
        field.getStyleClass().add("cinema-text-field");
    }

    private void showMessage(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.getDialogPane().getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        alert.getDialogPane().getStyleClass().add("cinema-dialog-pane");
        alert.showAndWait();
    }
}
