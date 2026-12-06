package tr.edu.cinema.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.Film;
import tr.edu.cinema.repository.FilmRepository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Function;

public class FilmView extends BorderPane {

    private final FilmRepository repository = new FilmRepository();
    private final TableView<Film> filmTable = new TableView<>();
    private final TextField searchField = new TextField();
    private final Label message = new Label();

    private final Label totalCount = new Label("0");
    private final Label activeCount = new Label("0");
    private final Label inactiveCount = new Label("0");

    public FilmView(AppUser user) {
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm()
        );
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));

        setTop(createHeader(user));
        setCenter(createMainContent());

        configureFilmTable();
        loadFilms();
    }

    private VBox createHeader(AppUser user) {
        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");

        Button backButton = new Button("Kontrol paneli");
        backButton.getStyleClass().add("cinema-secondary-button");
        backButton.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - " + user.roleName());
            stage.setScene(new Scene(new DashboardView(user), 1100, 760));
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(16, brand, spacer, backButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 18, 0));

        Label eyebrow = new Label("YÖNETİM  /  KATALOG");
        eyebrow.getStyleClass().add("cinema-brand");

        Label heading = new Label("Film yönetimi");
        heading.getStyleClass().add("cinema-heading");

        Label subtitle = new Label(
                "Film kataloğunu düzenle, afişleri yönet ve filmlerde ara."
        );
        subtitle.getStyleClass().add("cinema-subtitle");

        VBox intro = new VBox(8, eyebrow, heading, subtitle);
        intro.setPadding(new Insets(20, 0, 20, 0));

        return new VBox(8, topBar, intro);
    }

    private VBox createMainContent() {
        HBox summaryCards = new HBox(
                14,
                createSummaryCard("KATALOGDAKİ FİLMLER", totalCount, "#27301c"),
                createSummaryCard("AKTİF FİLMLER", activeCount, "#263523"),
                createSummaryCard("PASİF FİLMLER", inactiveCount, "#302a22")
        );
        summaryCards.setAlignment(Pos.CENTER_LEFT);

        searchField.setPromptText("Film adına göre ara...");
        searchField.setPrefHeight(42);
        searchField.getStyleClass().add("cinema-text-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button searchButton = new Button("Ara");
        searchButton.getStyleClass().add("cinema-primary-button");
        searchButton.setOnAction(event -> searchFilms());

        searchField.setOnAction(event -> searchFilms());

        Button showAllButton = new Button("Tüm filmler");
        showAllButton.getStyleClass().add("cinema-secondary-button");
        showAllButton.setOnAction(event -> {
            searchField.clear();
            loadFilms();
        });

        Button addButton = new Button("+ Film ekle");
        addButton.getStyleClass().add("cinema-primary-button");
        addButton.setOnAction(event -> showAddFilmDialog());

        Button editButton = new Button("Düzenle");
        editButton.getStyleClass().add("cinema-secondary-button");
        editButton.setOnAction(event -> {
            Film selectedFilm =
                    filmTable.getSelectionModel().getSelectedItem();

            if (selectedFilm == null) {
                showAlert(
                        Alert.AlertType.WARNING,
                        "Düzenlemek için önce tablodan bir film seç."
                );
                return;
            }

            showEditFilmDialog(selectedFilm);
        });

        Button deleteButton = new Button("Sil");
        deleteButton.getStyleClass().add("cinema-secondary-button");
        deleteButton.setStyle(
                "-fx-text-fill: #ffd1c8;" +
                        "-fx-border-color: #79453e;"
        );
        deleteButton.setOnAction(event -> deleteSelectedFilm());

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

        VBox toolbarCard = new VBox(10, searchBar);
        toolbarCard.setPadding(new Insets(16));
        toolbarCard.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );

        Label catalogTitle = new Label("Film kataloğu");
        catalogTitle.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #f5f5f0;"
        );

        Label catalogHint = new Label(
                "Bir filmi seçerek düzenleyebilir veya silebilirsin."
        );
        catalogHint.getStyleClass().add("cinema-subtitle");

        VBox tableHeading = new VBox(5, catalogTitle, catalogHint);

        VBox tableCard = new VBox(14, tableHeading, filmTable);
        tableCard.setPadding(new Insets(18));
        tableCard.setStyle(
                "-fx-background-color: #202321;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: #3b403b;" +
                        "-fx-border-radius: 16;"
        );
        VBox.setVgrow(filmTable, Priority.ALWAYS);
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

    private void configureFilmTable() {
        addColumn("ID", Film::filmId);
        addColumn("Film adı", Film::title);
        addColumn(
                "Afiş",
                film -> film.posterPath() == null
                        || film.posterPath().isBlank()
                        ? "Eklenmemiş"
                        : "Hazır"
        );
        addColumn("Süre", film -> film.durationMinutes() + " dk");
        addColumn("Yaş sınırı", Film::ageRating);
        addColumn("Çıkış tarihi", Film::releaseDate);
        addColumn("Durum", film -> film.active() ? "Aktif" : "Pasif");

        filmTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        filmTable.setPlaceholder(
                new Label("Bu aramada gösterilecek film bulunamadı.")
        );
        filmTable.setFixedCellSize(48);
        filmTable.setMinHeight(260);
        filmTable.getStyleClass().add("cinema-table");
        filmTable.setStyle(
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
            Function<Film, T> valueGetter
    ) {
        TableColumn<Film, T> column = new TableColumn<>(columnTitle);
        column.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(
                        valueGetter.apply(cell.getValue())
                )
        );
        filmTable.getColumns().add(column);
    }

    private void loadFilms() {
        try {
            showFilms(repository.findAll());
        } catch (SQLException ex) {
            message.setText("Filmler yüklenemedi: " + ex.getMessage());
        }
    }

    private void searchFilms() {
        try {
            String text = searchField.getText();

            if (text == null || text.isBlank()) {
                loadFilms();
                return;
            }

            showFilms(repository.searchByTitle(text.trim()));
        } catch (SQLException ex) {
            message.setText("Arama yapılamadı: " + ex.getMessage());
        }
    }

    private void showFilms(List<Film> films) {
        filmTable.getItems().setAll(films);

        long activeFilms = films.stream()
                .filter(Film::active)
                .count();

        totalCount.setText(String.valueOf(films.size()));
        activeCount.setText(String.valueOf(activeFilms));
        inactiveCount.setText(
                String.valueOf(films.size() - activeFilms)
        );
        message.setText(films.size() + " film listelendi.");
    }

    private void deleteSelectedFilm() {
        Film selectedFilm =
                filmTable.getSelectionModel().getSelectedItem();

        if (selectedFilm == null) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Silmek için önce tablodan bir film seç."
            );
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "\"" + selectedFilm.title() + "\" filmi silinsin mi?",
                ButtonType.CANCEL,
                ButtonType.OK
        );
        DialogTheme.apply(confirmation);
        confirmation.setHeaderText("Film silme onayı");

        confirmation.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        repository.deleteById(selectedFilm.filmId());
                        loadFilms();
                        message.setText("Film silindi.");
                    } catch (SQLException ex) {
                        showAlert(
                                Alert.AlertType.ERROR,
                                "Film silinemedi: " + ex.getMessage()
                        );
                    }
                });
    }

    private void showEditFilmDialog(Film selectedFilm) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Film bilgilerini düzenle");
        dialog.setHeaderText(selectedFilm.title());
        DialogTheme.apply(dialog);

        ButtonType saveButton = new ButtonType(
                "Kaydet",
                ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        TextField titleField = new TextField(selectedFilm.title());

        TextField posterPathField = new TextField(
                selectedFilm.posterPath() == null
                        ? ""
                        : selectedFilm.posterPath()
        );
        posterPathField.setPromptText("/posters/film-adi.jpg");

        Button choosePosterButton = new Button("Dosya seç");
        HBox posterPicker = new HBox(
                8,
                posterPathField,
                choosePosterButton
        );
        HBox.setHgrow(posterPathField, Priority.ALWAYS);
        choosePosterButton.setOnAction(
                event -> choosePoster(posterPathField)
        );

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(16));
        form.addRow(0, new Label("Film adı"), titleField);
        form.addRow(1, new Label("Afiş"), posterPicker);

        dialog.getDialogPane().setContent(form);

        dialog.showAndWait().ifPresent(button -> {
            if (button != saveButton) {
                return;
            }

            String title = titleField.getText().trim();

            if (title.isBlank()) {
                showAlert(
                        Alert.AlertType.WARNING,
                        "Film adı boş olamaz."
                );
                return;
            }

            String posterPath = posterPathField.getText().trim();

            Film updatedFilm = new Film(
                    selectedFilm.filmId(),
                    title,
                    selectedFilm.synopsis(),
                    selectedFilm.durationMinutes(),
                    selectedFilm.ageRating(),
                    selectedFilm.releaseDate(),
                    selectedFilm.active(),
                    posterPath.isBlank() ? null : posterPath
            );

            try {
                repository.update(updatedFilm);
                loadFilms();
                message.setText("Film bilgileri güncellendi.");
            } catch (SQLException ex) {
                showAlert(
                        Alert.AlertType.ERROR,
                        "Film güncellenemedi: " + ex.getMessage()
                );
            }
        });
    }

    private void showAddFilmDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Film ekle");
        dialog.setHeaderText("Yeni film bilgilerini gir.");
        DialogTheme.apply(dialog);

        ButtonType saveButton = new ButtonType(
                "Kaydet",
                ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        TextField titleField = new TextField();
        titleField.setPromptText("Film adı");

        TextArea synopsisField = new TextArea();
        synopsisField.setPromptText("Kısa açıklama");
        synopsisField.setPrefRowCount(3);

        TextField durationField = new TextField();
        durationField.setPromptText("Örn. 110");

        ComboBox<String> ageRatingField = new ComboBox<>();
        ageRatingField.getItems().addAll(
                "GENEL",
                "7+",
                "13+",
                "18+"
        );
        ageRatingField.setValue("GENEL");

        DatePicker releaseDateField = new DatePicker();

        TextField posterPathField = new TextField();
        posterPathField.setPromptText("/posters/film-adi.jpg");

        Button choosePosterButton = new Button("Dosya seç");
        HBox posterPicker = new HBox(
                8,
                posterPathField,
                choosePosterButton
        );
        HBox.setHgrow(posterPathField, Priority.ALWAYS);
        choosePosterButton.setOnAction(
                event -> choosePoster(posterPathField)
        );

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(16));
        form.addRow(0, new Label("Film adı"), titleField);
        form.addRow(1, new Label("Açıklama"), synopsisField);
        form.addRow(2, new Label("Süre (dakika)"), durationField);
        form.addRow(3, new Label("Yaş sınırı"), ageRatingField);
        form.addRow(4, new Label("Çıkış tarihi"), releaseDateField);
        form.addRow(5, new Label("Afiş"), posterPicker);

        dialog.getDialogPane().setContent(form);

        dialog.showAndWait().ifPresent(button -> {
            if (button != saveButton) {
                return;
            }

            try {
                String title = titleField.getText().trim();
                String synopsis = synopsisField.getText().trim();
                int duration = Integer.parseInt(
                        durationField.getText().trim()
                );

                if (title.isBlank()) {
                    throw new IllegalArgumentException(
                            "Film adı boş olamaz."
                    );
                }

                if (duration < 1 || duration > 600) {
                    throw new IllegalArgumentException(
                            "Süre 1 ile 600 dakika arasında olmalı."
                    );
                }

                String posterPath = posterPathField.getText().trim();

                Film film = new Film(
                        0,
                        title,
                        synopsis,
                        duration,
                        ageRatingField.getValue(),
                        releaseDateField.getValue(),
                        true,
                        posterPath.isBlank() ? null : posterPath
                );

                repository.insert(film);
                loadFilms();
                message.setText("Film eklendi.");
            } catch (Exception ex) {
                showAlert(
                        Alert.AlertType.ERROR,
                        "Film eklenemedi: " + ex.getMessage()
                );
            }
        });
    }

    private void choosePoster(TextField posterPathField) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Film afişi seç");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Resim dosyaları",
                        "*.png",
                        "*.jpg",
                        "*.jpeg",
                        "*.gif"
                )
        );

        Stage stage = (Stage) getScene().getWindow();
        File selectedFile = chooser.showOpenDialog(stage);

        if (selectedFile == null) {
            return;
        }

        try {
            Path posterDirectory = Path.of(
                    "src",
                    "main",
                    "resources",
                    "posters"
            );
            Files.createDirectories(posterDirectory);

            Path destination =
                    posterDirectory.resolve(selectedFile.getName());

            Files.copy(
                    selectedFile.toPath(),
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            posterPathField.setText(
                    "/posters/" + selectedFile.getName()
            );

            showAlert(
                    Alert.AlertType.INFORMATION,
                    "Afiş projeye eklendi."
            );
        } catch (IOException ex) {
            showAlert(
                    Alert.AlertType.ERROR,
                    "Afiş kopyalanamadı: " + ex.getMessage()
            );
        }
    }

    private void showAlert(Alert.AlertType type, String text) {
        Alert alert = new Alert(type, text);
        DialogTheme.apply(alert);
        alert.showAndWait();
    }
}