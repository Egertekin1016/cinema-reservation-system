package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.Film;
import tr.edu.cinema.model.Screening;
import tr.edu.cinema.repository.ScreeningRepository;
import tr.edu.cinema.service.TicketPricing;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class ScreeningView extends BorderPane {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");
    private static final DateTimeFormatter DATE_LABEL =
            DateTimeFormatter.ofPattern("d MMMM", TURKISH);
    private static final DateTimeFormatter WEEKDAY_LABEL =
            DateTimeFormatter.ofPattern("EEEE", TURKISH);
    private static final DateTimeFormatter TIME_LABEL =
            DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter ADMIN_DATE_LABEL =
            DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm");

    private final AppUser user;
    private final Film selectedFilm;
    private final ScreeningRepository repository = new ScreeningRepository();
    private final TextField searchField = new TextField();
    private final ComboBox<String> cinemaChoice = new ComboBox<>();
    private final Label message = new Label();
    private final VBox scheduleContent = new VBox(16);
    private final HBox dateChoices = new HBox(10);
    private final HBox cinemaFilter = new HBox(12);
    private final VBox showtimeGroups = new VBox(14);
    private final VBox managementRows = new VBox(10);
    private List<Screening> allScreenings = List.of();
    private LocalDate selectedDate;
    private Screening selectedScreening;
    private Button continueButton;

    public ScreeningView(AppUser user) {
        this(user, null);
    }

    public ScreeningView(AppUser user, Film selectedFilm) {
        this.user = user;
        this.selectedFilm = selectedFilm;

        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Button backButton = new Button(
                selectedFilm == null ? "Kontrol paneli" : "Film kataloğu"
        );
        backButton.getStyleClass().add("cinema-secondary-button");
        backButton.setOnAction(event -> returnToPreviousScreen());

        HBox topBar = new HBox(16, brand, backButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 16, 0));

        Label eyebrow = new Label("CINEMA  /  SEANS SEÇİMİ");
        eyebrow.getStyleClass().add("cinema-brand");
        Label heading = new Label(selectedFilm == null
                ? "Yaklaşan seanslar"
                : selectedFilm.title() + " için seans seç");
        heading.getStyleClass().add("cinema-heading");
        Label subtitle = new Label(selectedFilm == null
                ? "Programı incele, seansları film ve saat bilgisiyle görüntüle."
                : "Tarihi seç, uygun saatlerden birine dokun ve koltuğunu ayır.");
        subtitle.getStyleClass().add("cinema-subtitle");
        VBox intro = new VBox(7, eyebrow, heading, subtitle);
        intro.setPadding(new Insets(22, 0, 16, 0));

        searchField.setPromptText("Film veya sinema adına göre ara...");
        searchField.getStyleClass().add("cinema-text-field");
        searchField.setPrefHeight(42);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        Button searchButton = new Button("Ara");
        searchButton.getStyleClass().add("cinema-primary-button");
        searchButton.setOnAction(event -> searchScreenings());
        Button showAllButton = new Button("Tüm seanslar");
        showAllButton.getStyleClass().add("cinema-secondary-button");
        showAllButton.setOnAction(event -> {
            searchField.clear();
            renderScreenings(allScreenings);
        });
        HBox searchBar = new HBox(10, searchField, searchButton, showAllButton);
        searchBar.setAlignment(Pos.CENTER_LEFT);
        boolean showSearch = selectedFilm == null;
        searchBar.setVisible(showSearch);
        searchBar.setManaged(showSearch);

        dateChoices.setAlignment(Pos.CENTER_LEFT);
        dateChoices.getStyleClass().add("screening-date-choices");
        cinemaChoice.setPromptText("Tüm sinemalar");
        cinemaChoice.setMinWidth(300);
        cinemaChoice.getStyleClass().add("cinema-combo-box");
        Label cinemaLabel = new Label("Sinema seç");
        cinemaLabel.getStyleClass().add("screening-venue-title");
        cinemaFilter.getChildren().setAll(cinemaLabel, cinemaChoice);
        cinemaFilter.setAlignment(Pos.CENTER_LEFT);
        cinemaFilter.getStyleClass().add("screening-cinema-filter");
        cinemaChoice.setOnAction(event -> {
            selectedDate = null;
            selectedScreening = null;
            continueButton.setDisable(true);
            if (selectedFilm != null) {
                renderCustomerSchedule(allScreenings);
            }
        });
        showtimeGroups.getStyleClass().add("screening-groups");
        managementRows.getStyleClass().add("screening-groups");
        scheduleContent.setPadding(new Insets(14, 0, 12, 0));

        continueButton = new Button("Koltuk seçimine geç");
        continueButton.getStyleClass().add("cinema-primary-button");
        continueButton.setDisable(true);
        continueButton.setOnAction(event -> openSeatSelection());
        boolean customer = "CUSTOMER".equals(user.roleName());
        continueButton.setVisible(customer);
        continueButton.setManaged(customer);

        message.getStyleClass().add("cinema-status");
        VBox content = new VBox(12, intro, searchBar, scheduleContent,
                continueButton, message);
        VBox.setVgrow(scheduleContent, Priority.ALWAYS);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("cinema-scroll-pane");
        setTop(topBar);
        setCenter(scrollPane);

        loadScreenings();
    }

    private void loadScreenings() {
        try {
            allScreenings = selectedFilm == null
                    ? repository.findUpcoming()
                    : repository.findUpcomingByFilm(selectedFilm.filmId());
            renderScreenings(allScreenings);
        } catch (SQLException ex) {
            message.setText("Seanslar yüklenemedi: " + ex.getMessage());
        }
    }

    private void searchScreenings() {
        String query = searchField.getText().trim().toLowerCase(TURKISH);
        if (query.isBlank()) {
            renderScreenings(allScreenings);
            return;
        }
        List<Screening> filtered = allScreenings.stream()
                .filter(screening -> screening.filmTitle().toLowerCase(TURKISH)
                        .contains(query)
                        || screening.cinemaName().toLowerCase(TURKISH)
                        .contains(query)
                        || screening.auditoriumName().toLowerCase(TURKISH)
                        .contains(query))
                .toList();
        renderScreenings(filtered);
    }

    private void renderScreenings(List<Screening> screenings) {
        selectedScreening = null;
        continueButton.setDisable(true);
        scheduleContent.getChildren().clear();
        if (screenings.isEmpty()) {
            Label empty = new Label("Uygun seans bulunamadı.");
            empty.getStyleClass().add("cinema-subtitle");
            scheduleContent.getChildren().add(empty);
            message.setText("0 seans listelendi.");
            return;
        }

        if (selectedFilm != null && "CUSTOMER".equals(user.roleName())) {
            renderCustomerSchedule(screenings);
        } else {
            renderManagementSchedule(screenings);
        }
        message.setText(screenings.size() + " seans listelendi.");
    }

    private void renderCustomerSchedule(List<Screening> screenings) {
        List<String> cinemaNames = screenings.stream()
                .map(Screening::cinemaName)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        String currentCinema = cinemaChoice.getValue();
        if (cinemaChoice.getItems().size() != cinemaNames.size() + 1
                || !cinemaChoice.getItems().subList(1,
                cinemaChoice.getItems().size()).equals(cinemaNames)) {
            cinemaChoice.getItems().setAll("Tüm sinemalar");
            cinemaChoice.getItems().addAll(cinemaNames);
            cinemaChoice.setValue(currentCinema != null
                    && cinemaChoice.getItems().contains(currentCinema)
                    ? currentCinema : "Tüm sinemalar");
        } else if (currentCinema == null) {
            cinemaChoice.setValue("Tüm sinemalar");
        }

        List<Screening> cinemaScreenings = "Tüm sinemalar".equals(
                cinemaChoice.getValue()) ? screenings : screenings.stream()
                .filter(screening -> screening.cinemaName().equals(
                        cinemaChoice.getValue()))
                .toList();
        Map<LocalDate, List<Screening>> byDate = new TreeMap<>();
        cinemaScreenings.stream().sorted(
                        Comparator.comparing(Screening::startsAt))
                .forEach(screening -> byDate.computeIfAbsent(
                        screening.startsAt().toLocalDate(), key ->
                                new java.util.ArrayList<>()).add(screening));

        if (byDate.isEmpty()) {
            scheduleContent.getChildren().setAll(cinemaFilter);
            Label empty = new Label("Bu sinemada uygun seans bulunamadı.");
            empty.getStyleClass().add("cinema-subtitle");
            scheduleContent.getChildren().add(empty);
            return;
        }
        if (selectedDate == null || !byDate.containsKey(selectedDate)) {
            selectedDate = byDate.keySet().iterator().next();
        }

        dateChoices.getChildren().clear();
        for (LocalDate date : byDate.keySet()) {
            Button dateButton = new Button(
                    DATE_LABEL.format(date) + "\n" + WEEKDAY_LABEL.format(date)
            );
            dateButton.getStyleClass().add("screening-date-button");
            if (date.equals(selectedDate)) {
                dateButton.getStyleClass().add("screening-date-button-active");
            }
            dateButton.setOnAction(event -> {
                selectedDate = date;
                selectedScreening = null;
                continueButton.setDisable(true);
                renderCustomerSchedule(screenings);
            });
            dateChoices.getChildren().add(dateButton);
        }

        scheduleContent.getChildren().setAll(cinemaFilter, dateChoices);
        showtimeGroups.getChildren().clear();
        List<Screening> dateScreenings = byDate.get(selectedDate);
        Map<String, List<Screening>> byVenue = new java.util.LinkedHashMap<>();
        dateScreenings.forEach(screening -> byVenue.computeIfAbsent(
                screening.cinemaName() + " · " + screening.auditoriumName(),
                key -> new java.util.ArrayList<>()).add(screening));

        byVenue.forEach((venue, venueScreenings) -> {
            Label venueLabel = new Label(venue);
            venueLabel.getStyleClass().add("screening-venue-title");
            FlowPane times = new FlowPane(10, 10);
            times.getStyleClass().add("screening-time-choices");
            for (Screening screening : venueScreenings) {
                Label time = new Label(TIME_LABEL.format(
                        screening.startsAt().toLocalTime()));
                time.setStyle("-fx-text-fill: #20221f; -fx-font-weight: bold; -fx-font-size: 14px;");
                VBox priceContent = new VBox(3);
                priceContent.setAlignment(Pos.CENTER);
                Label availability = new Label(
                        screening.availableSeats() + " / "
                                + screening.seatCapacity() + " koltuk boş");
                availability.setStyle(
                        "-fx-text-fill: #60645c; -fx-font-size: 10px;");
                if (TicketPricing.isWednesday(screening.startsAt())) {
                    Label oldPrice = new Label(screening.ticketPrice() + " TL");
                    oldPrice.setStyle("-fx-strikethrough: true; -fx-text-fill: #60645c; -fx-font-size: 10px;");
                    Label deal = new Label("HALK GÜNÜ  %20 İNDİRİM");
                    deal.setStyle("-fx-text-fill: #82910f; -fx-font-size: 9px; -fx-font-weight: bold;");
                    Label newPrice = new Label(TicketPricing.discountedPrice(
                            screening.ticketPrice(), screening.startsAt()) + " TL");
                    newPrice.setStyle("-fx-text-fill: #20221f; -fx-font-weight: bold; -fx-font-size: 12px;");
                    priceContent.getChildren().addAll(
                            time, deal, oldPrice, newPrice, availability);
                } else {
                    Label price = new Label(screening.ticketPrice() + " TL");
                    price.setStyle("-fx-text-fill: #20221f; -fx-font-size: 11px;");
                    priceContent.getChildren().addAll(time, price, availability);
                }
                Button timeButton = new Button();
                timeButton.setGraphic(priceContent);
                timeButton.setMinWidth(112);
                timeButton.getStyleClass().add("screening-time-button");
                timeButton.setDisable(screening.availableSeats() == 0);
                timeButton.setOnAction(event -> {
                    selectedScreening = screening;
                    continueButton.setDisable(false);
                    renderCustomerSchedule(screenings);
                });
                if (selectedScreening != null
                        && selectedScreening.screeningId()
                        == screening.screeningId()) {
                    timeButton.getStyleClass().add("screening-time-button-active");
                }
                times.getChildren().add(timeButton);
            }
            VBox venueCard = new VBox(12, venueLabel, times);
            venueCard.getStyleClass().add("screening-venue-card");
            showtimeGroups.getChildren().add(venueCard);
        });
        scheduleContent.getChildren().add(showtimeGroups);
    }

    private void renderManagementSchedule(List<Screening> screenings) {
        managementRows.getChildren().clear();
        screenings.stream().sorted(Comparator.comparing(Screening::startsAt))
                .forEach(screening -> managementRows.getChildren().add(
                        createManagementCard(screening)));
        scheduleContent.getChildren().setAll(managementRows);
    }

    private VBox createManagementCard(Screening screening) {
        Label title = new Label(screening.filmTitle());
        title.getStyleClass().add("screening-row-title");
        Label venue = new Label(screening.cinemaName() + "  ·  "
                + screening.auditoriumName());
        venue.getStyleClass().add("cinema-subtitle");
        Label date = new Label(ADMIN_DATE_LABEL.format(
                screening.startsAt().toLocalDateTime()));
        date.getStyleClass().add("screening-row-date");
        Label price = new Label(screening.ticketPrice() + " TL");
        price.getStyleClass().add("screening-row-price");
        Label capacity = new Label(screening.availableSeats() + " / "
                + screening.seatCapacity() + " koltuk boş");
        capacity.getStyleClass().add("cinema-subtitle");

        VBox details = new VBox(6, title, venue);
        HBox.setHgrow(details, Priority.ALWAYS);
        VBox when = new VBox(4, date, price, capacity);
        when.setAlignment(Pos.CENTER_RIGHT);
        HBox row = new HBox(18, details, when);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("screening-management-card");
        if ("CUSTOMER".equals(user.roleName())) {
            row.setCursor(javafx.scene.Cursor.HAND);
            row.setOnMouseClicked(event -> {
                selectedScreening = screening;
                openSeatSelection();
            });
        }
        VBox wrapper = new VBox(row);
        return wrapper;
    }

    private void openSeatSelection() {
        if (selectedScreening == null) {
            message.setText("Önce bir seans saati seç.");
            return;
        }
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle("Sinema - Koltuk seçimi");
        stage.setScene(new Scene(
                new SeatSelectionView(user, selectedFilm, selectedScreening),
                1100,
                760
        ));
    }

    private void returnToPreviousScreen() {
        Stage stage = (Stage) getScene().getWindow();
        if (selectedFilm == null) {
            stage.setTitle("Sinema - " + user.roleName());
            stage.setScene(new Scene(new DashboardView(user), 1100, 760));
        } else {
            stage.setTitle("Sinema - Film kataloğu");
            stage.setScene(new Scene(new FilmCatalogView(user), 1100, 760));
        }
    }
}
