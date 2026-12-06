package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.Film;
import tr.edu.cinema.model.Screening;
import tr.edu.cinema.model.SeatMapSeat;
import tr.edu.cinema.service.ReservationEmailService;
import tr.edu.cinema.service.TicketPricing;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class ReservationConfirmationView extends BorderPane {

    public ReservationConfirmationView(
            AppUser user,
            Screening screening,
            long reservationId,
            List<SeatMapSeat> selectedSeats,
            Film film
    ) {
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Label account = new Label(
                user.fullName() + "  ·  " + user.roleName()
        );
        account.getStyleClass().add("cinema-subtitle");

        HBox topBar = new HBox(16, brand, account);
        topBar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 18, 0));
        setTop(topBar);

        StackPane poster = createPoster(film, screening.filmTitle());

        Label successIcon = new Label("✓");
        successIcon.getStyleClass().add("confirmation-success");

        Label heading = new Label("Rezervasyon tamamlandı");
        heading.getStyleClass().add("cinema-heading");
        heading.setWrapText(true);

        HBox successHeading = new HBox(12, successIcon, heading);
        successHeading.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(
                "Koltukların senin için ayrıldı. Rezervasyon numaranı " +
                        "sonraki işlemlerde kullanabilirsin."
        );
        description.setWrapText(true);
        description.getStyleClass().add("cinema-subtitle");

        Label reference = new Label("Rezervasyon No:  #" + reservationId);
        reference.getStyleClass().add("confirmation-reference");

        String seatNames = selectedSeats.stream()
                .map(SeatMapSeat::displayName)
                .collect(Collectors.joining(", "));

        Label detailsTitle = new Label("Bilet detayları");
        detailsTitle.setStyle(
                "-fx-text-fill: #f5f5ef; -fx-font-size: 19px; " +
                        "-fx-font-weight: bold;"
        );

        VBox details = new VBox(
                12,
                detailsTitle,
                detailRow("Film", screening.filmTitle()),
                detailRow("Sinema", screening.cinemaName()),
                detailRow("Salon", screening.auditoriumName()),
                detailRow(
                        "Tarih ve saat",
                        screening.startsAt().format(
                                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                        )
                ),
                detailRow("Koltuklar", seatNames),
                detailRow("Bilet sayısı", selectedSeats.size() + " adet")
        );

        boolean halkGunu = TicketPricing.isWednesday(screening.startsAt());
        BigDecimal unitPrice = TicketPricing.discountedPrice(
                screening.ticketPrice(), screening.startsAt());
        BigDecimal totalPrice = unitPrice.multiply(
                BigDecimal.valueOf(selectedSeats.size()));
        if (halkGunu) {
            HBox regularPrice = detailRow("Normal fiyat",
                    screening.ticketPrice() + " TL / bilet");
            ((Label) regularPrice.getChildren().get(1)).setStyle(
                    "-fx-strikethrough: true; -fx-text-fill: #9da39b;");
            details.getChildren().add(regularPrice);
            details.getChildren().add(detailRow("Halk Günü indirimi",
                    "%20 · " + TicketPricing.discountAmount(
                            screening.ticketPrice(), screening.startsAt())
                            + " TL / bilet"));
        }
        details.getChildren().add(detailRow("Bilet fiyatı", unitPrice + " TL"));
        details.getChildren().add(detailRow("Toplam", totalPrice + " TL"));

        Label emailStatus = new Label("Bilet e-postası hazırlanıyor…");
        emailStatus.getStyleClass().add("cinema-subtitle");
        Thread mailThread = new Thread(() -> {
            String status = ReservationEmailService.sendTicket(user, screening,
                    reservationId, seatNames, selectedSeats.size(), film);
            Platform.runLater(() -> emailStatus.setText(status));
        }, "reservation-email");
        mailThread.setDaemon(true);
        mailThread.start();

        Button homeButton = new Button("Kontrol paneline dön");
        homeButton.getStyleClass().add("cinema-primary-button");
        homeButton.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - " + user.roleName());
            stage.setScene(new Scene(
                    new DashboardView(user), 1100, 760
            ));
        });

        VBox information = new VBox(
                16,
                successHeading,
                description,
                reference,
                details,
                emailStatus,
                homeButton
        );
        information.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(information, Priority.ALWAYS);

        HBox confirmationCard = new HBox(24, poster, information);
        confirmationCard.getStyleClass().add("confirmation-card");
        confirmationCard.setAlignment(Pos.CENTER_LEFT);

        setCenter(confirmationCard);
    }

    private StackPane createPoster(Film film, String filmTitle) {
        StackPane poster = new StackPane();
        poster.getStyleClass().add("confirmation-poster");
        poster.setPrefSize(270, 410);
        poster.setMinSize(270, 410);
        poster.setMaxSize(270, 410);

        Rectangle clip = new Rectangle(270, 410);
        clip.setArcWidth(22);
        clip.setArcHeight(22);
        poster.setClip(clip);

        boolean imageLoaded = false;

        if (film != null
                && film.posterPath() != null
                && !film.posterPath().isBlank()) {
            try (InputStream stream =
                         getClass().getResourceAsStream(film.posterPath())) {
                if (stream != null) {
                    Image image = new Image(stream);
                    if (!image.isError()) {
                        ImageView imageView = new ImageView(image);
                        imageView.setFitWidth(270);
                        imageView.setFitHeight(410);
                        imageView.setPreserveRatio(false);
                        poster.getChildren().add(imageView);
                        imageLoaded = true;
                    }
                }
            } catch (Exception ignored) {
                // Afiş bulunamazsa film adıyla yer tutucu gösterilir.
            }
        }

        if (!imageLoaded) {
            Label fallbackBrand = new Label("CINEMA");
            fallbackBrand.setStyle(
                    "-fx-text-fill: #c0cf39; -fx-font-size: 16px; " +
                            "-fx-font-weight: bold;"
            );

            Label fallbackTitle = new Label(filmTitle);
            fallbackTitle.setWrapText(true);
            fallbackTitle.setStyle(
                    "-fx-text-fill: white; -fx-font-size: 28px; " +
                            "-fx-font-weight: bold;"
            );

            Label fallbackCaption = new Label("BİLETİN HAZIR");
            fallbackCaption.setStyle(
                    "-fx-text-fill: #e1e6c0; -fx-font-size: 12px; " +
                            "-fx-font-weight: bold;"
            );

            VBox fallback = new VBox(
                    18, fallbackBrand, fallbackTitle, fallbackCaption
            );
            fallback.setAlignment(Pos.BOTTOM_LEFT);
            fallback.setPadding(new Insets(24));
            poster.getChildren().add(fallback);
        } else {
            VBox overlay = new VBox(10);
            overlay.setAlignment(Pos.BOTTOM_LEFT);
            overlay.setPadding(new Insets(22));
            overlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            overlay.setStyle(
                    "-fx-background-color: linear-gradient(" +
                            "to top, rgba(0,0,0,0.82), transparent 70%);"
            );

            Label posterTitle = new Label(filmTitle);
            posterTitle.setWrapText(true);
            posterTitle.setStyle(
                    "-fx-text-fill: white; -fx-font-size: 23px; " +
                            "-fx-font-weight: bold;"
            );

            Label caption = new Label("BİLETİN HAZIR");
            caption.setStyle(
                    "-fx-text-fill: #e1e6c0; -fx-font-size: 12px; " +
                            "-fx-font-weight: bold;"
            );

            overlay.getChildren().addAll(posterTitle, caption);
            StackPane.setAlignment(overlay, Pos.BOTTOM_LEFT);
            poster.getChildren().add(overlay);
        }

        return poster;
    }

    private HBox detailRow(String labelText, String valueText) {
        Label label = new Label(labelText);
        label.getStyleClass().add("confirmation-detail-label");
        label.setMinWidth(105);

        Label value = new Label(valueText);
        value.getStyleClass().add("confirmation-detail-value");
        value.setWrapText(true);

        HBox row = new HBox(10, label, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
