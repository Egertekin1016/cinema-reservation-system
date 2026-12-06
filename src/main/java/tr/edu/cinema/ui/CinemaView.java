package tr.edu.cinema.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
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
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.Cinema;
import tr.edu.cinema.repository.CinemaRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class CinemaView extends BorderPane {

    private final CinemaRepository repository = new CinemaRepository();
    private final TableView<Cinema> cinemaTable = new TableView<>();
    private final TextField searchField = new TextField();
    private final Label message = new Label();

    private final Label cinemaCount = new Label("0");
    private final Label cityCount = new Label("0");
    private final Label selectedCinemaName =
            new Label("Henüz seçilmedi");

    public CinemaView(AppUser user) {
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        setTop(createHeader(user));
        setCenter(createMainContent());

        configureCinemaTable();

        cinemaTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldCinema, newCinema) ->
                        selectedCinemaName.setText(
                                newCinema == null
                                        ? "Henüz seçilmedi"
                                        : newCinema.cinemaName()
                        )
                );

        loadCinemas();
    }

    private VBox createHeader(AppUser user) {
        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button backButton = new Button("Kontrol paneli");
        backButton.getStyleClass().add("cinema-secondary-button");
        backButton.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - " + user.roleName());
            stage.setScene(new Scene(new DashboardView(user), 1100, 760));
        });

        HBox topBar = new HBox(16, brand, spacer, backButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 18, 0));

        Label eyebrow = new Label("YÖNETİM  /  LOKASYONLAR");
        eyebrow.getStyleClass().add("cinema-brand");

        Label heading = new Label("Sinema yönetimi");
        heading.getStyleClass().add("cinema-heading");

        Label subtitle = new Label(
                "Sinema lokasyonlarını, adresleri ve iletişim bilgilerini yönet."
        );
        subtitle.getStyleClass().add("cinema-subtitle");

        VBox intro = new VBox(8, eyebrow, heading, subtitle);
        intro.setPadding(new Insets(20, 0, 20, 0));

        return new VBox(8, topBar, intro);
    }

    private VBox createMainContent() {
        HBox summaryCards = new HBox(
                14,
                createSummaryCard(
                        "GÖRÜNEN SİNEMA",
                        cinemaCount,
                        "#27301c"
                ),
                createSummaryCard(
                        "FARKLI ŞEHİR",
                        cityCount,
                        "#263523"
                ),
                createSummaryCard(
                        "SEÇİLİ SİNEMA",
                        selectedCinemaName,
                        "#302a22"
                )
        );
        summaryCards.setAlignment(Pos.CENTER_LEFT);

        searchField.setPromptText("Sinema adına veya şehre göre ara...");
        searchField.setPrefHeight(42);
        searchField.getStyleClass().add("cinema-text-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(event -> searchCinemas());

        Button searchButton = new Button("Ara");
        searchButton.getStyleClass().add("cinema-primary-button");
        searchButton.setOnAction(event -> searchCinemas());

        Button showAllButton = new Button("Tüm sinemalar");
        showAllButton.getStyleClass().add("cinema-secondary-button");
        showAllButton.setOnAction(event -> {
            searchField.clear();
            loadCinemas();
        });

        Button addButton = new Button("+ Sinema ekle");
        addButton.getStyleClass().add("cinema-primary-button");
        addButton.setOnAction(event -> addCinema());

        Button editButton = new Button("Düzenle");
        editButton.getStyleClass().add("cinema-secondary-button");
        editButton.setOnAction(event -> editSelectedCinema());

        Button deleteButton = new Button("Sil");
        deleteButton.getStyleClass().add("cinema-secondary-button");
        deleteButton.setStyle(
                "-fx-text-fill: #ffd1c8;" +
                        "-fx-border-color: #79453e;"
        );
        deleteButton.setOnAction(event -> deleteSelectedCinema());

        HBox searchBar = new HBox(
                10,
                searchField,
                searchButton,
                showAllButton,
                addButton,
                editButton,
                deleteButton
        );
        searchBar.setAlignment(Pos.CENTER_LEFT);

        VBox toolbarCard = new VBox(searchBar);
        toolbarCard.setPadding(new Insets(16));
        toolbarCard.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );

        Label tableTitle = new Label("Sinema kataloğu");
        tableTitle.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #f5f5f0;"
        );

        Label tableHint = new Label(
                "Bir sinemayı seçerek bilgilerini düzenleyebilir veya silebilirsin."
        );
        tableHint.getStyleClass().add("cinema-subtitle");

        VBox tableHeading = new VBox(5, tableTitle, tableHint);

        VBox tableCard = new VBox(14, tableHeading, cinemaTable);
        tableCard.setPadding(new Insets(18));
        tableCard.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );
        VBox.setVgrow(cinemaTable, Priority.ALWAYS);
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
                "-fx-font-size: 23px;" +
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

    private void configureCinemaTable() {
        addColumn("ID", Cinema::cinemaId);
        addColumn("Sinema adı", Cinema::cinemaName);
        addColumn("Adres", Cinema::address);
        addColumn("Şehir", Cinema::city);
        addColumn(
                "Telefon",
                cinema -> cinema.phone() == null
                        || cinema.phone().isBlank()
                        ? "Belirtilmemiş"
                        : cinema.phone()
        );

        cinemaTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        cinemaTable.setFixedCellSize(48);
        cinemaTable.setMinHeight(260);

        Label emptyLabel = new Label(
                "Bu aramada gösterilecek sinema bulunamadı."
        );
        emptyLabel.getStyleClass().add("cinema-subtitle");
        cinemaTable.setPlaceholder(emptyLabel);

        cinemaTable.getStyleClass().add("cinema-table");
        cinemaTable.setStyle(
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

    private <T> void addColumn(
            String columnTitle,
            Function<Cinema, T> valueGetter
    ) {
        TableColumn<Cinema, T> column =
                new TableColumn<>(columnTitle);

        column.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(
                        valueGetter.apply(cell.getValue())
                )
        );

        cinemaTable.getColumns().add(column);
    }

    private void loadCinemas() {
        try {
            showCinemas(repository.findAll());
        } catch (SQLException ex) {
            showError("Sinemalar yüklenemedi: " + ex.getMessage());
        }
    }

    private void searchCinemas() {
        try {
            String text = searchField.getText();

            if (text == null || text.isBlank()) {
                loadCinemas();
                return;
            }

            showCinemas(repository.search(text.trim()));
        } catch (SQLException ex) {
            showError("Arama yapılamadı: " + ex.getMessage());
        }
    }

    private void addCinema() {
        showCinemaDialog(null);
    }

    private void editSelectedCinema() {
        Cinema selected =
                cinemaTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showWarning("Düzenlemek için önce tablodan bir sinema seç.");
            return;
        }

        showCinemaDialog(selected);
    }

    private void showCinemaDialog(Cinema existingCinema) {
        boolean isNew = existingCinema == null;

        Dialog<Cinema> dialog = new Dialog<>();
        dialog.setTitle(
                isNew ? "Sinema ekle" : "Sinema bilgilerini düzenle"
        );
        dialog.setHeaderText(
                isNew
                        ? "Yeni sinema bilgilerini gir."
                        : "Sinema bilgilerini güncelle."
        );
        DialogTheme.apply(dialog);

        ButtonType saveButton = new ButtonType(
                "Kaydet",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        TextField nameField = new TextField(
                isNew ? "" : existingCinema.cinemaName()
        );
        nameField.setPromptText("Sinema adı");

        TextField addressField = new TextField(
                isNew ? "" : existingCinema.address()
        );
        addressField.setPromptText("Adres");

        TextField cityField = new TextField(
                isNew ? "" : existingCinema.city()
        );
        cityField.setPromptText("Şehir");

        TextField phoneField = new TextField(
                isNew ? "" : existingCinema.phone()
        );
        phoneField.setPromptText("Telefon (isteğe bağlı)");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(16));
        form.addRow(0, new Label("Sinema adı"), nameField);
        form.addRow(1, new Label("Adres"), addressField);
        form.addRow(2, new Label("Şehir"), cityField);
        form.addRow(3, new Label("Telefon"), phoneField);

        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> {
            if (button != saveButton) {
                return null;
            }

            long cinemaId = isNew
                    ? 0
                    : existingCinema.cinemaId();

            return new Cinema(
                    cinemaId,
                    nameField.getText().trim(),
                    addressField.getText().trim(),
                    cityField.getText().trim(),
                    phoneField.getText().trim()
            );
        });

        dialog.showAndWait().ifPresent(cinema -> {
            if (cinema.cinemaName().isBlank()
                    || cinema.address().isBlank()
                    || cinema.city().isBlank()) {
                showWarning(
                        "Sinema adı, adres ve şehir boş olamaz."
                );
                return;
            }

            try {
                if (isNew) {
                    repository.insert(cinema);
                    message.setText("Sinema eklendi.");
                } else {
                    repository.update(cinema);
                    message.setText("Sinema güncellendi.");
                }

                loadCinemas();
            } catch (SQLException ex) {
                showError(
                        "Sinema kaydedilemedi: " + ex.getMessage()
                );
            }
        });
    }

    private void deleteSelectedCinema() {
        Cinema selected =
                cinemaTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showWarning("Silmek için önce tablodan bir sinema seç.");
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "\"" + selected.cinemaName() + "\" silinsin mi?",
                ButtonType.CANCEL,
                ButtonType.OK
        );
        DialogTheme.apply(confirmation);
        confirmation.setHeaderText("Sinema silme onayı");

        confirmation.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        repository.deleteById(selected.cinemaId());
                        loadCinemas();
                        message.setText("Sinema silindi.");
                    } catch (SQLException ex) {
                        showError(
                                "Sinema silinemedi: " + ex.getMessage()
                        );
                    }
                });
    }

    private void showCinemas(List<Cinema> cinemas) {
        cinemaTable.getItems().setAll(cinemas);
        cinemaCount.setText(String.valueOf(cinemas.size()));

        long differentCities = cinemas.stream()
                .map(Cinema::city)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(city -> !city.isBlank())
                .distinct()
                .count();

        cityCount.setText(String.valueOf(differentCities));
        selectedCinemaName.setText("Henüz seçilmedi");
        cinemaTable.getSelectionModel().clearSelection();

        message.setText(cinemas.size() + " sinema listelendi.");
    }

    private void showWarning(String text) {
        showAlert(Alert.AlertType.WARNING, text);
    }

    private void showError(String text) {
        message.setText(text);
        showAlert(Alert.AlertType.ERROR, text);
    }

    private void showAlert(Alert.AlertType type, String text) {
        Alert alert = new Alert(type, text);
        DialogTheme.apply(alert);
        alert.showAndWait();
    }
}