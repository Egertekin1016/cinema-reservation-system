package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.ReservationSummary;
import tr.edu.cinema.service.ReservationService;

import java.io.File;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReservationView extends BorderPane {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm");

    private static final String POSTER_FOLDER =
            "C:\\veritabani\\posterler";

    private final AppUser user;
    private final ReservationService service = new ReservationService();
    private final VBox reservationCards = new VBox(16);
    private final Label message = new Label();
    private final HBox filters = new HBox(10);
    private List<ReservationSummary> allReservations = List.of();
    private String selectedFilter = "Tümü";

    public ReservationView(AppUser user) {
        this.user = user;

        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        setTop(createHeader());
        setCenter(createContent());

        loadReservations();
    }

    private VBox createHeader() {
        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Label account = new Label(
                user.fullName() + "  ·  " + user.roleName()
        );
        account.getStyleClass().add("cinema-subtitle");

        Button backButton = new Button("Kontrol paneli");
        backButton.getStyleClass().add("cinema-secondary-button");
        backButton.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - " + user.roleName());
            stage.setScene(new Scene(new DashboardView(user), 1100, 760));
        });

        HBox topBar = new HBox(16, brand, account, backButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 18, 0));

        Label eyebrow = new Label("CINEMA  /  BİLETLER");
        eyebrow.getStyleClass().add("cinema-brand");

        boolean staffOrAdmin = canViewAllReservations();

        Label heading = new Label(
                staffOrAdmin ? "Rezervasyonlar" : "Rezervasyonlarım"
        );
        heading.getStyleClass().add("cinema-heading");

        Button refreshButton = new Button("Yenile");
        refreshButton.getStyleClass().add("cinema-secondary-button");
        refreshButton.setOnAction(event -> loadReservations());

        HBox titleRow = new HBox(16, heading, refreshButton);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label subtitle = new Label(
                staffOrAdmin
                        ? "Müşteri biletlerini görüntüle ve gerekirse iptal et."
                        : "Biletlerini görüntüle; gerekirse rezervasyonunu iptal et."
        );
        subtitle.getStyleClass().add("cinema-subtitle");

        VBox intro = new VBox(8, eyebrow, titleRow, subtitle);
        intro.setPadding(new Insets(20, 0, 18, 0));

        return new VBox(8, topBar, intro);
    }

    private VBox createContent() {
        createFilters();
        reservationCards.setFillWidth(true);
        reservationCards.setPadding(new Insets(4, 6, 16, 4));

        ScrollPane scrollPane = new ScrollPane(reservationCards);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle(
                "-fx-background: transparent;" +
                        "-fx-background-color: transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        message.getStyleClass().add("cinema-status");

        VBox content = new VBox(12, filters, scrollPane, message);
        VBox.setVgrow(content, Priority.ALWAYS);
        return content;
    }

    private void createFilters() {
        filters.getChildren().setAll(
                filterButton("Tümü"),
                filterButton("Yaklaşan"),
                filterButton("Geçmiş / İptal")
        );
        filters.setAlignment(Pos.CENTER_LEFT);
    }

    private Button filterButton(String title) {
        Button button = new Button(title);
        button.getStyleClass().add(title.equals(selectedFilter)
                ? "cinema-primary-button" : "cinema-secondary-button");
        button.setOnAction(event -> {
            selectedFilter = title;
            createFilters();
            renderReservations();
        });
        return button;
    }

    private boolean canViewAllReservations() {
        return "ADMIN".equals(user.roleName())
                || "STAFF".equals(user.roleName());
    }

    private void loadReservations() {
        try {
            allReservations = service.findReservations(
                    user.userId(), canViewAllReservations());
            renderReservations();
        } catch (SQLException ex) {
            showError(
                    "Rezervasyonlar yüklenemedi: " + ex.getMessage()
            );
        }
    }

    private void renderReservations() {
        List<ReservationSummary> visible = new ArrayList<>(allReservations);
        if ("Yaklaşan".equals(selectedFilter)) {
            visible.removeIf(item -> !"CONFIRMED".equals(item.status())
                    || !item.startsAt().isAfter(OffsetDateTime.now()));
        } else if ("Geçmiş / İptal".equals(selectedFilter)) {
            visible.removeIf(item -> "CONFIRMED".equals(item.status())
                    && item.startsAt().isAfter(OffsetDateTime.now()));
        }

        reservationCards.getChildren().clear();
        if (visible.isEmpty()) {
            Label emptyLabel = new Label(switch (selectedFilter) {
                case "Yaklaşan" -> "Yaklaşan rezervasyonun bulunmuyor.";
                case "Geçmiş / İptal" -> "Geçmiş veya iptal edilmiş bilet yok.";
                default -> "Henüz gösterilecek rezervasyon yok.";
            });
            emptyLabel.getStyleClass().add("cinema-subtitle");
            emptyLabel.setPadding(new Insets(24));
            reservationCards.getChildren().add(emptyLabel);
        } else {
            for (ReservationSummary reservation : visible) {
                reservationCards.getChildren().add(
                        createReservationCard(reservation));
            }
        }
        message.setText(visible.size() + " rezervasyon listelendi.");
    }

    private HBox createReservationCard(
            ReservationSummary reservation
    ) {
        HBox card = new HBox(22);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(18));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 18;"
        );

        StackPane poster = createPoster(reservation.filmTitle());

        VBox details = new VBox(11);
        details.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(details, Priority.ALWAYS);

        Label filmTitle = new Label(reservation.filmTitle());
        filmTitle.setWrapText(true);
        filmTitle.setStyle(
                "-fx-font-size: 22px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #f5f5f0;"
        );

        Label venue = new Label(
                reservation.cinemaName()
                        + "  ·  "
                        + reservation.auditoriumName()
        );
        venue.setWrapText(true);
        venue.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #c4c9c1;"
        );

        Label dateTime = new Label(
                "SEANS     "
                        + reservation.startsAt().format(DATE_FORMAT)
        );
        dateTime.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #e7eadd;"
        );

        Label seats = new Label(
                "KOLTUKLAR     " + reservation.seatLabels()
        );
        seats.setWrapText(true);
        seats.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #e7eadd;"
        );

        details.getChildren().addAll(
                filmTitle,
                venue,
                dateTime,
                seats
        );

        VBox sideInfo = new VBox(12);
        sideInfo.setAlignment(Pos.CENTER_RIGHT);
        sideInfo.setMinWidth(150);

        Label status = createStatusLabel(reservation.status());

        Label total = new Label(
                formatPrice(reservation.totalPrice()) + " TL"
        );
        total.setStyle(
                "-fx-font-size: 20px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #a6bd20;"
        );

        sideInfo.getChildren().addAll(status, total);

        if ("CONFIRMED".equals(reservation.status())
                && reservation.startsAt().isAfter(
                OffsetDateTime.now().plusHours(1))) {
            Button cancelButton = new Button("Bileti iptal et");
            cancelButton.getStyleClass().add("cinema-secondary-button");
            cancelButton.setStyle(
                    "-fx-text-fill: #ffd1c8;" +
                            "-fx-border-color: #79453e;"
            );
            cancelButton.setOnAction(event ->
                    cancelReservation(reservation)
            );
            sideInfo.getChildren().add(cancelButton);
        } else if ("CONFIRMED".equals(reservation.status())) {
            Label cancellationInfo = new Label("İptal süresi doldu");
            cancellationInfo.setWrapText(true);
            cancellationInfo.setStyle("-fx-text-fill: #c9a47a;");
            sideInfo.getChildren().add(cancellationInfo);
        }

        card.getChildren().addAll(poster, details, sideInfo);
        return card;
    }

    private StackPane createPoster(String filmTitle) {
        StackPane posterBox = new StackPane();
        posterBox.setMinSize(132, 190);
        posterBox.setPrefSize(132, 190);
        posterBox.setMaxSize(132, 190);
        posterBox.setStyle(
                "-fx-background-color: #39451b;" +
                        "-fx-background-radius: 12;"
        );

        String fileName = posterFileNameFor(filmTitle);
        if (fileName == null) {
            posterBox.getChildren().add(createPosterFallback());
            return posterBox;
        }

        File posterFile = new File(POSTER_FOLDER, fileName);
        if (!posterFile.isFile()) {
            posterBox.getChildren().add(createPosterFallback());
            return posterBox;
        }

        Image image = new Image(posterFile.toURI().toString(), true);
        ImageView imageView = new ImageView(image);
        imageView.setFitWidth(132);
        imageView.setFitHeight(190);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);

        posterBox.getChildren().add(imageView);
        return posterBox;
    }

    private Label createPosterFallback() {
        Label fallback = new Label("CINEMA");
        fallback.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;"
        );
        return fallback;
    }

    private String posterFileNameFor(String filmTitle) {
        String title = filmTitle.toLowerCase(Locale.ROOT);

        if (title.contains("doomsday")) {
            return "doomsday.jpg";
        }
        if (title.contains("ultron")) {
            return "ageofultron.jpg";
        }
        if (title.contains("infinity")) {
            return "infinitywar.jpg";
        }
        if (title.contains("endgame")) {
            return "endgame.jpg";
        }
        if (title.contains("toy story")) {
            return "toystory5.jpg";
        }
        if (title.contains("incredibles")) {
            return "incredibles.jpg";
        }
        if (title.contains("coco")) {
            return "coco.jpg";
        }
        if (title.contains("cars")) {
            return "cars.jpg";
        }
        if (title.contains("soul")) {
            return "soul.jpg";
        }
        if (title.contains("onward")) {
            return "onward.jpg";
        }
        if (title.contains("avengers")) {
            return "avengers2012.jpg";
        }

        return null;
    }

    private Label createStatusLabel(String statusValue) {
        boolean confirmed = "CONFIRMED".equals(statusValue);

        Label status = new Label(
                confirmed ? "ONAYLANDI" : "İPTAL EDİLDİ"
        );
        status.setPadding(new Insets(7, 11, 7, 11));
        status.setStyle(
                confirmed
                        ? "-fx-background-color: #3e541a;" +
                        "-fx-background-radius: 14;" +
                        "-fx-text-fill: #d9ee82;" +
                        "-fx-font-weight: bold;"
                        : "-fx-background-color: #59352f;" +
                        "-fx-background-radius: 14;" +
                        "-fx-text-fill: #ffd1c8;" +
                        "-fx-font-weight: bold;"
        );
        return status;
    }

    private String formatPrice(java.math.BigDecimal price) {
        return price
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private void cancelReservation(ReservationSummary selected) {
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                selected.filmTitle()
                        + " rezervasyonu iptal edilsin mi?",
                ButtonType.CANCEL,
                ButtonType.OK
        );
        confirmation.setHeaderText("Rezervasyon iptali");

        confirmation.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        service.cancelReservation(
                                selected.reservationId(),
                                user.userId(),
                                canViewAllReservations()
                        );

                        loadReservations();
                        message.setText(
                                "Rezervasyon iptal edildi; koltuk tekrar müsait."
                        );
                    } catch (SQLException ex) {
                        showError(
                                "Rezervasyon iptal edilemedi: "
                                        + ex.getMessage()
                        );
                    }
                });
    }

    private void showError(String text) {
        message.setText(text);
        new Alert(Alert.AlertType.ERROR, text).showAndWait();
    }
}
