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
import tr.edu.cinema.model.Genre;
import tr.edu.cinema.repository.GenreRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class GenreView extends BorderPane {

    private final GenreRepository repository = new GenreRepository();
    private final TableView<Genre> genreTable = new TableView<>();
    private final TextField searchField = new TextField();
    private final Label message = new Label();

    private final Label genreCount = new Label("0");
    private final Label selectedGenreName = new Label("Henüz seçilmedi");

    public GenreView(AppUser user) {
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        setTop(createHeader(user));
        setCenter(createMainContent());

        configureGenreTable();

        genreTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldGenre, newGenre) ->
                        selectedGenreName.setText(
                                newGenre == null
                                        ? "Henüz seçilmedi"
                                        : newGenre.genreName()
                        )
                );

        loadGenres();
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

        Label eyebrow = new Label("YÖNETİM  /  KATALOG");
        eyebrow.getStyleClass().add("cinema-brand");

        Label heading = new Label("Tür yönetimi");
        heading.getStyleClass().add("cinema-heading");

        Label subtitle = new Label(
                "Film türlerini düzenle, ara ve katalog kategorilerini yönet."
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
                        "GÖRÜNEN TÜR SAYISI",
                        genreCount,
                        "#27301c"
                ),
                createSummaryCard(
                        "SEÇİLİ TÜR",
                        selectedGenreName,
                        "#263523"
                )
        );
        summaryCards.setAlignment(Pos.CENTER_LEFT);

        searchField.setPromptText("Tür adına göre ara...");
        searchField.setPrefHeight(42);
        searchField.getStyleClass().add("cinema-text-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(event -> searchGenres());

        Button searchButton = new Button("Ara");
        searchButton.getStyleClass().add("cinema-primary-button");
        searchButton.setOnAction(event -> searchGenres());

        Button showAllButton = new Button("Tüm türler");
        showAllButton.getStyleClass().add("cinema-secondary-button");
        showAllButton.setOnAction(event -> {
            searchField.clear();
            loadGenres();
        });

        Button addButton = new Button("+ Tür ekle");
        addButton.getStyleClass().add("cinema-primary-button");
        addButton.setOnAction(event -> addGenre());

        Button editButton = new Button("Düzenle");
        editButton.getStyleClass().add("cinema-secondary-button");
        editButton.setOnAction(event -> editSelectedGenre());

        Button deleteButton = new Button("Sil");
        deleteButton.getStyleClass().add("cinema-secondary-button");
        deleteButton.setStyle(
                "-fx-text-fill: #ffd1c8;" +
                        "-fx-border-color: #79453e;"
        );
        deleteButton.setOnAction(event -> deleteSelectedGenre());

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

        Label tableTitle = new Label("Tür kataloğu");
        tableTitle.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #f5f5f0;"
        );

        Label tableHint = new Label(
                "Bir türü seçerek adını düzenleyebilir veya silebilirsin."
        );
        tableHint.getStyleClass().add("cinema-subtitle");

        VBox tableHeading = new VBox(5, tableTitle, tableHint);

        VBox tableCard = new VBox(14, tableHeading, genreTable);
        tableCard.setPadding(new Insets(18));
        tableCard.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );
        VBox.setVgrow(genreTable, Priority.ALWAYS);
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
                "-fx-font-size: 24px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #b1c92b;"
        );

        VBox card = new VBox(8, titleLabel, value);
        card.setPadding(new Insets(16, 20, 16, 20));
        card.setMinWidth(220);
        card.setStyle(
                "-fx-background-color: " + backgroundColor + ";" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );

        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private void configureGenreTable() {
        TableColumn<Genre, Long> idColumn =
                new TableColumn<>("ID");
        idColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(
                        cell.getValue().genreId()
                )
        );
        idColumn.setMaxWidth(100);

        TableColumn<Genre, String> nameColumn =
                new TableColumn<>("Tür adı");
        nameColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(
                        cell.getValue().genreName()
                )
        );

        genreTable.getColumns().addAll(idColumn, nameColumn);
        genreTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        genreTable.setFixedCellSize(48);
        genreTable.setMinHeight(260);

        Label emptyLabel = new Label(
                "Bu aramada gösterilecek tür bulunamadı."
        );
        emptyLabel.getStyleClass().add("cinema-subtitle");
        genreTable.setPlaceholder(emptyLabel);

        genreTable.getStyleClass().add("cinema-table");
        genreTable.setStyle(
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

    private void loadGenres() {
        try {
            showGenres(repository.findAll());
        } catch (SQLException ex) {
            showError("Türler yüklenemedi: " + ex.getMessage());
        }
    }

    private void searchGenres() {
        try {
            String text = searchField.getText();

            if (text == null || text.isBlank()) {
                loadGenres();
                return;
            }

            showGenres(repository.searchByName(text.trim()));
        } catch (SQLException ex) {
            showError("Arama yapılamadı: " + ex.getMessage());
        }
    }

    private void addGenre() {
        Dialog<String> dialog = createGenreDialog("Tür ekle", "");
        Optional<String> result = dialog.showAndWait();

        result.ifPresent(name -> {
            if (name.isBlank()) {
                showError("Tür adı boş olamaz.");
                return;
            }

            try {
                repository.insert(new Genre(0, name.trim()));
                loadGenres();
                message.setText("Tür eklendi.");
            } catch (SQLException ex) {
                showError("Tür eklenemedi: " + ex.getMessage());
            }
        });
    }

    private void editSelectedGenre() {
        Genre selected =
                genreTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showWarning("Düzenlemek için önce tablodan bir tür seç.");
            return;
        }

        Dialog<String> dialog = createGenreDialog(
                "Tür adını düzenle",
                selected.genreName()
        );

        dialog.showAndWait().ifPresent(name -> {
            if (name.isBlank()) {
                showError("Tür adı boş olamaz.");
                return;
            }

            try {
                repository.update(new Genre(
                        selected.genreId(),
                        name.trim()
                ));
                loadGenres();
                message.setText("Tür güncellendi.");
            } catch (SQLException ex) {
                showError("Tür güncellenemedi: " + ex.getMessage());
            }
        });
    }

    private void deleteSelectedGenre() {
        Genre selected =
                genreTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showWarning("Silmek için önce tablodan bir tür seç.");
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "\"" + selected.genreName() + "\" türü silinsin mi?",
                ButtonType.CANCEL,
                ButtonType.OK
        );
        DialogTheme.apply(confirmation);
        confirmation.setHeaderText("Tür silme onayı");

        confirmation.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        repository.deleteById(selected.genreId());
                        loadGenres();
                        message.setText("Tür silindi.");
                    } catch (SQLException ex) {
                        showError("Tür silinemedi: " + ex.getMessage());
                    }
                });
    }

    private Dialog<String> createGenreDialog(
            String title,
            String currentName
    ) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText("Tür adını gir.");
        DialogTheme.apply(dialog);

        ButtonType saveButton = new ButtonType(
                "Kaydet",
                ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        TextField nameField = new TextField(currentName);
        nameField.setPromptText("Örn. Bilim Kurgu");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(16));
        form.addRow(0, new Label("Tür adı"), nameField);

        dialog.getDialogPane().setContent(form);
        dialog.setResultConverter(button ->
                button == saveButton
                        ? nameField.getText().trim()
                        : null
        );

        return dialog;
    }

    private void showGenres(List<Genre> genres) {
        genreTable.getItems().setAll(genres);
        genreCount.setText(String.valueOf(genres.size()));
        selectedGenreName.setText("Henüz seçilmedi.");
        genreTable.getSelectionModel().clearSelection();
        message.setText(genres.size() + " tür listelendi.");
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