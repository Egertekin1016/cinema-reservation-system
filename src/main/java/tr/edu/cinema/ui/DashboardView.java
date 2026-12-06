package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;

import java.util.List;

public class DashboardView extends BorderPane {

    private final AppUser user;

    public DashboardView(AppUser user) {
        this.user = user;

        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");

        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Label userLabel = new Label(
                user.fullName() + "   ·   " + user.roleName()
        );
        userLabel.getStyleClass().add("cinema-subtitle");

        Button logoutButton = new Button("Çıkış yap");
        logoutButton.getStyleClass().add("cinema-secondary-button");
        logoutButton.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema Film ve Rezervasyon Sistemi");
            stage.setScene(new Scene(new LoginView(), 1000, 640));
        });

        HBox header = new HBox(20, brand, userLabel, logoutButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 32, 18, 32));
        header.getStyleClass().add("cinema-topbar");
        HBox.setHgrow(brand, Priority.ALWAYS);
        setTop(header);

        Label eyebrow = new Label("SİNEMA YÖNETİM PLATFORMU");
        eyebrow.getStyleClass().add("cinema-brand");

        Label heading = new Label("Kontrol paneli");
        heading.getStyleClass().add("cinema-heading");

        Label subtitle = new Label(
                "Merhaba " + user.fullName()
                        + ", yapmak istediğin işlemi seç."
        );
        subtitle.getStyleClass().add("cinema-subtitle");

        FlowPane cards = new FlowPane();
        cards.setHgap(18);
        cards.setVgap(18);
        cards.setPrefWrapLength(860);

        for (String item : menuItemsFor(user.roleName())) {
            cards.getChildren().add(createCard(item));
        }

        VBox content = new VBox(14, eyebrow, heading, subtitle, cards);
        content.setPadding(new Insets(40));
        setCenter(content);
    }

    private List<String> menuItemsFor(String role) {
        return switch (role) {
            case "ADMIN" -> List.of(
                    "Film yönetimi",
                    "Tür yönetimi",
                    "Sinema yönetimi",
                    "Seanslar",
                    "Raporlar",
                    "Kullanıcılar",
                    "Rezervasyonlar"
            );
            case "STAFF" -> List.of(
                    "Film yönetimi",
                    "Tür yönetimi",
                    "Sinema yönetimi",
                    "Seanslar",
                    "Raporlar",
                    "Rezervasyonlar"
            );
            default -> List.of(
                    "Filmleri keşfet",
                    "Seansları görüntüle",
                    "Rezervasyonlarım"
            );
        };
    }

    private VBox createCard(String titleText) {
        Label marker = new Label("CINEMA  /  İŞLEM");
        marker.getStyleClass().add("cinema-brand");

        Label title = new Label(titleText);
        title.setStyle(
                "-fx-text-fill: #f5f5ef; -fx-font-size: 19px; " +
                        "-fx-font-weight: bold;"
        );

        Label description = new Label(descriptionFor(titleText));
        description.getStyleClass().add("cinema-subtitle");
        description.setWrapText(true);

        Label arrow = new Label("→");
        arrow.setStyle(
                "-fx-text-fill: #a6b51f; -fx-font-size: 24px; " +
                        "-fx-font-weight: bold;"
        );

        VBox card = new VBox(14, marker, title, description, arrow);
        card.getStyleClass().add("cinema-card");
        card.setPrefSize(260, 180);
        card.setPadding(new Insets(22));
        card.setCursor(Cursor.HAND);

        card.setOnMouseClicked(event -> openMenu(titleText));

        return card;
    }

    private String descriptionFor(String title) {
        return switch (title) {
            case "Film yönetimi" ->
                    "Filmleri görüntüle, ara ve kayıtlarını yönet.";
            case "Tür yönetimi" ->
                    "Film türlerini ekle ve düzenle.";
            case "Sinema yönetimi" ->
                    "Sinema bilgilerini ve kayıtlarını yönet.";
            case "Seanslar", "Seansları görüntüle" ->
                    "Filmleri ve yaklaşan seansları keşfet.";
            case "Kullanıcılar" ->
                    "Hesapları, rolleri ve kullanıcı durumlarını yönet.";
            case "Raporlar" ->
                    "Satışları, popüler filmleri ve seans doluluğunu incele.";
            case "Rezervasyonlar", "Rezervasyonlarım" ->
                    "Rezervasyonları görüntüle ve yönet.";
            case "Filmleri keşfet" ->
                    "Afişlere göz at ve filmin için seans seç.";
            default -> "İşlemi açmak için karta tıkla.";
        };
    }

    private void openMenu(String titleText) {
        Stage stage = (Stage) getScene().getWindow();

        switch (titleText) {
            case "Film yönetimi" -> {
                stage.setTitle("Sinema - Film yönetimi");
                stage.setScene(new Scene(new FilmView(user), 1100, 760));
            }
            case "Filmleri keşfet" -> {
                stage.setTitle("Sinema - Film kataloğu");
                stage.setScene(new Scene(new FilmCatalogView(user), 1100, 760));
            }
            case "Tür yönetimi" -> {
                stage.setTitle("Sinema - Tür yönetimi");
                stage.setScene(new Scene(new GenreView(user), 1100, 760));
            }
            case "Sinema yönetimi" -> {
                stage.setTitle("Sinema - Sinema yönetimi");
                stage.setScene(new Scene(new CinemaView(user), 1100, 760));
            }
            case "Seanslar", "Seansları görüntüle" -> {
                stage.setTitle("Sinema - Seanslar");
                stage.setScene(new Scene(new ScreeningView(user), 1100, 760));
            }
            case "Kullanıcılar" -> {
                stage.setTitle("Sinema - Kullanıcı yönetimi");
                stage.setScene(new Scene(new UserView(user), 1100, 760));
            }
            case "Raporlar" -> {
                stage.setTitle("Sinema - Yönetici raporları");
                stage.setScene(new Scene(new ReportView(user), 1100, 760));
            }
            case "Rezervasyonlar", "Rezervasyonlarım" -> {
                stage.setTitle("Sinema - Rezervasyonlar");
                stage.setScene(new Scene(new ReservationView(user), 1100, 760));
            }
        }
    }
}
