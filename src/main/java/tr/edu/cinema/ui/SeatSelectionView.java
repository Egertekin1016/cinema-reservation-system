package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.Film;
import tr.edu.cinema.model.Screening;
import tr.edu.cinema.model.SeatMapSeat;
import tr.edu.cinema.service.ReservationService;
import tr.edu.cinema.service.TicketPricing;
import javafx.scene.control.ScrollPane;
import java.io.InputStream;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class SeatSelectionView extends BorderPane {

    private final AppUser user;
    private final Film film;
    private final Screening screening;
    private final ReservationService reservationService =
            new ReservationService();
    private final SeatMapView seatMap = new SeatMapView();
    private final Label message = new Label();

    public SeatSelectionView(
            AppUser user,
            Film film,
            Screening screening
    ) {
        this.user = user;
        this.film = film;
        this.screening = screening;

        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Button backButton = new Button("← Seanslara dön");
        backButton.getStyleClass().add("cinema-secondary-button");
        backButton.setOnAction(event -> returnToScreenings());

        HBox topBar = new HBox(16, brand, backButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 16, 0));

        Label step1 = new Label("✓  FİLM");
        step1.getStyleClass().add("cinema-step-active");

        Label step2 = new Label("✓  SEANS");
        step2.getStyleClass().add("cinema-step-active");

        Label step3 = new Label("3  KOLTUK");
        step3.getStyleClass().add("cinema-step-active");

        Label step4 = new Label("4  TAMAM");
        step4.getStyleClass().add("cinema-step-inactive");

        HBox steps = new HBox(12, step1, step2, step3, step4);
        steps.setAlignment(Pos.CENTER_LEFT);
        steps.setPadding(new Insets(14, 0, 18, 0));

        Label heading = new Label("Koltuk seçimi");
        heading.getStyleClass().add("cinema-heading");

        Label subtitle = new Label(
                "Boş koltukları seç. Dolu koltuklar gri görünür ve seçilemez."
        );
        subtitle.getStyleClass().add("cinema-subtitle");

        VBox titleArea = new VBox(8, heading, subtitle);

        StackPane poster = createPoster();
        VBox sessionInfo = createSessionInfo();

        HBox sessionCard = new HBox(20, poster, sessionInfo);
        sessionCard.getStyleClass().add("confirmation-card");
        sessionCard.setAlignment(Pos.CENTER_LEFT);

        Label mapTitle = new Label("Koltuk haritası");
        mapTitle.setStyle(
                "-fx-text-fill: #f5f5ef; -fx-font-size: 19px; " +
                        "-fx-font-weight: bold;"
        );

        Button refreshButton = new Button("Haritayı yenile");
        refreshButton.getStyleClass().add("cinema-secondary-button");
        refreshButton.setOnAction(event -> loadSeatMap());

        Button reserveButton = new Button("Seçilen koltukları ayır");
        reserveButton.getStyleClass().add("cinema-primary-button");
        reserveButton.setOnAction(event -> reserveSelectedSeats());

        HBox mapHeader = new HBox(12, mapTitle, refreshButton);
        mapHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(mapTitle, Priority.ALWAYS);

        message.getStyleClass().add("cinema-status");

        VBox mapPanel = new VBox(
                14, mapHeader, seatMap, reserveButton, message
        );
        mapPanel.getStyleClass().add("cinema-panel");

        VBox content = new VBox(
                16, steps, titleArea, sessionCard, mapPanel
        );
        content.setPadding(new Insets(0, 0, 20, 0));

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("cinema-scroll-pane");

        setTop(topBar);
        setCenter(scrollPane);

        loadSeatMap();
    }

    private VBox createSessionInfo() {
        Label filmTitle = new Label(
                film == null ? screening.filmTitle() : film.title()
        );
        filmTitle.setStyle(
                "-fx-text-fill: #f5f5ef; -fx-font-size: 23px; " +
                        "-fx-font-weight: bold;"
        );
        filmTitle.setWrapText(true);

        Label cinema = detailLabel(
                "SİNEMA",
                screening.cinemaName()
        );

        Label auditorium = detailLabel(
                "SALON",
                screening.auditoriumName()
        );

        Label startsAt = detailLabel(
                "TARİH VE SAAT",
                screening.startsAt().format(
                        DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm")
                )
        );

        VBox price = new VBox(4);
        Label priceHeading = detailLabel("BİLET FİYATI", "");
        price.getChildren().add(priceHeading);
        if (TicketPricing.isWednesday(screening.startsAt())) {
            Label oldPrice = new Label("Normal fiyat: " + screening.ticketPrice()
                    + " TL / koltuk");
            oldPrice.setStyle("-fx-strikethrough: true; -fx-text-fill: #9da39b;");
            Label deal = new Label("HALK GÜNÜ  ·  %20 İNDİRİM");
            deal.setStyle("-fx-text-fill: #c0cf39; -fx-font-weight: bold;");
            Label newPrice = detailLabel("İNDİRİMLİ FİYAT",
                    TicketPricing.discountedPrice(screening.ticketPrice(),
                            screening.startsAt()) + " TL / koltuk");
            price.getChildren().addAll(oldPrice, deal, newPrice);
        } else {
            price.getChildren().add(detailLabel("", screening.ticketPrice()
                    + " TL / koltuk"));
        }

        VBox info = new VBox(12, filmTitle, cinema, auditorium, startsAt, price);
        info.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);
        return info;
    }

    private Label detailLabel(String heading, String value) {
        Label label = new Label(heading + "   " + value);
        label.getStyleClass().add("confirmation-detail-value");
        label.setWrapText(true);
        return label;
    }

    private StackPane createPoster() {
        StackPane poster = new StackPane();
        poster.getStyleClass().add("confirmation-poster");
        poster.setPrefSize(150, 220);
        poster.setMinSize(150, 220);
        poster.setMaxSize(150, 220);

        String posterPath = film == null ? null : film.posterPath();

        if (posterPath != null && !posterPath.isBlank()) {
            try (InputStream stream =
                         getClass().getResourceAsStream(posterPath)) {
                if (stream != null) {
                    Image image = new Image(stream);

                    if (!image.isError()) {
                        ImageView imageView = new ImageView(image);
                        imageView.setFitWidth(150);
                        imageView.setFitHeight(220);
                        imageView.setPreserveRatio(false);
                        poster.getChildren().add(imageView);
                        return poster;
                    }
                }
            } catch (Exception ignored) {
                // Afiş yoksa aşağıdaki yer tutucu gösterilir.
            }
        }

        Label placeholder = new Label(
                "CINEMA\n\n" + screening.filmTitle()
        );
        placeholder.setWrapText(true);
        placeholder.setAlignment(Pos.CENTER);
        placeholder.setStyle(
                "-fx-text-fill: #f5f5ef; -fx-font-size: 17px; " +
                        "-fx-font-weight: bold;"
        );
        poster.getChildren().add(placeholder);
        return poster;
    }

    private void loadSeatMap() {
        try {
            List<SeatMapSeat> seats =
                    reservationService.findSeatMap(
                            screening.screeningId()
                    );

            seatMap.showSeats(seats);

            long available = seats.stream()
                    .filter(SeatMapSeat::available)
                    .count();
            long occupied = seats.size() - available;

            message.setText(
                    available + " boş, " + occupied + " dolu koltuk."
            );
        } catch (SQLException ex) {
            message.setText(
                    "Koltuk haritası yüklenemedi: " + ex.getMessage()
            );
        }
    }

    private void reserveSelectedSeats() {
        List<SeatMapSeat> selectedSeats = seatMap.selectedSeats();

        if (selectedSeats.isEmpty()) {
            message.setText("Haritadan en az bir boş koltuk seç.");
            return;
        }

        List<Long> selectedSeatIds = selectedSeats.stream()
                .map(SeatMapSeat::seatId)
                .toList();

        try {
            long reservationId = reservationService.reserveSeats(
                    user.userId(),
                    screening.screeningId(),
                    selectedSeatIds
            );

            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - Rezervasyon tamamlandı");
            stage.setScene(new Scene(
                    new ReservationConfirmationView(
                            user,
                            screening,
                            reservationId,
                            selectedSeats,
                            film
                    ),
                    1100,
                    760
            ));
        } catch (SQLException ex) {
            new Alert(
                    Alert.AlertType.ERROR,
                    "Rezervasyon yapılamadı: " + ex.getMessage()
            ).showAndWait();

            loadSeatMap();
        }
    }

    private void returnToScreenings() {
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle(
                "Sinema - " + screening.filmTitle() + " seansları"
        );
        stage.setScene(new Scene(
                new ScreeningView(user, film),
                1100,
                760
        ));
    }
}
