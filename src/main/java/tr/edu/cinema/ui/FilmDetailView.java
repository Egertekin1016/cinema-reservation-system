package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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
import tr.edu.cinema.repository.FavoriteRepository;

import java.io.InputStream;
import java.sql.SQLException;

public class FilmDetailView extends BorderPane {

    private final AppUser user;
    private final Film film;
    private final FavoriteRepository favoriteRepository =
            new FavoriteRepository();
    private final Button favoriteButton = new Button();
    private boolean isFavorite;

    public FilmDetailView(AppUser user, Film film) {
        this.user = user;
        this.film = film;
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm());
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));
        setTop(createHeader());
        setCenter(createContent());
        refreshFavoriteState();
    }

    private HBox createHeader() {
        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");
        Button back = new Button("← Filmlere dön");
        back.getStyleClass().add("cinema-secondary-button");
        back.setOnAction(event -> showCatalog());
        HBox header = new HBox(16, brand, back);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        header.getStyleClass().add("cinema-topbar");
        header.setPadding(new Insets(0, 0, 18, 0));
        return header;
    }

    private ScrollPane createContent() {
        StackPane poster = createPoster();
        VBox details = new VBox(18);
        details.setAlignment(Pos.CENTER_LEFT);
        details.setPadding(new Insets(24));
        HBox.setHgrow(details, Priority.ALWAYS);

        Label eyebrow = new Label("FİLM DETAYI");
        eyebrow.getStyleClass().add("cinema-brand");
        Label title = new Label(film.title());
        title.getStyleClass().add("cinema-heading");
        title.setWrapText(true);

        HBox badges = new HBox(10,
                badge(film.ageRating() == null ? "GENEL" : film.ageRating()),
                badge(film.durationMinutes() + " dakika"));
        if (film.releaseDate() != null) {
            badges.getChildren().add(badge("Vizyon " + film.releaseDate()));
        }

        Label synopsisHeading = new Label("Film hakkında");
        synopsisHeading.getStyleClass().add("screening-row-title");
        Label synopsis = new Label(film.synopsis() == null
                || film.synopsis().isBlank()
                ? "Bu film için henüz açıklama eklenmemiş."
                : film.synopsis());
        synopsis.setWrapText(true);
        synopsis.getStyleClass().add("cinema-subtitle");
        synopsis.setStyle("-fx-font-size: 16px; -fx-line-spacing: 5px;");

        Button sessionsButton = new Button("Seansları ve biletleri gör");
        sessionsButton.getStyleClass().add("cinema-primary-button");
        sessionsButton.setOnAction(event -> openSessions());
        favoriteButton.getStyleClass().add("cinema-secondary-button");
        favoriteButton.setOnAction(event -> toggleFavorite());

        HBox actions = new HBox(10, sessionsButton, favoriteButton);
        actions.setAlignment(Pos.CENTER_LEFT);
        details.getChildren().addAll(eyebrow, title, badges,
                synopsisHeading, synopsis, actions);

        HBox layout = new HBox(22, poster, details);
        layout.setAlignment(Pos.CENTER_LEFT);
        layout.getStyleClass().add("cinema-panel");
        layout.setPadding(new Insets(20));
        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.getStyleClass().add("cinema-scroll-pane");
        return scroll;
    }

    private StackPane createPoster() {
        StackPane frame = new StackPane();
        frame.getStyleClass().add("film-poster-frame");
        frame.setPrefSize(280, 390);
        frame.setMinSize(280, 390);
        frame.setMaxSize(280, 390);
        String path = film.posterPath();
        if (path != null && !path.isBlank()) {
            try (InputStream stream = getClass().getResourceAsStream(path)) {
                if (stream != null) {
                    Image image = new Image(stream);
                    if (!image.isError()) {
                        ImageView view = new ImageView(image);
                        view.setFitWidth(280);
                        view.setFitHeight(390);
                        view.setPreserveRatio(false);
                        frame.getChildren().add(view);
                    }
                }
            } catch (Exception ignored) {
                // Poster yüklenemezse metinli yer tutucu gösterilir.
            }
        }
        if (frame.getChildren().isEmpty()) {
            Label placeholder = new Label(film.title());
            placeholder.setWrapText(true);
            placeholder.getStyleClass().add("film-poster-placeholder");
            frame.getChildren().add(placeholder);
        }
        return frame;
    }

    private Label badge(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("film-age-badge");
        return label;
    }

    private void refreshFavoriteState() {
        try {
            isFavorite = favoriteRepository.findFilmIds(user.userId())
                    .contains(film.filmId());
            favoriteButton.setText(isFavorite
                    ? "♥ Favorilerimde" : "♡ Favoriye ekle");
        } catch (SQLException ex) {
            favoriteButton.setText("Favoriler yüklenemedi");
            favoriteButton.setDisable(true);
        }
    }

    private void toggleFavorite() {
        try {
            if (isFavorite) {
                favoriteRepository.remove(user.userId(), film.filmId());
            } else {
                favoriteRepository.add(user.userId(), film.filmId());
            }
            refreshFavoriteState();
        } catch (SQLException ex) {
            favoriteButton.setText("Favori kaydedilemedi");
        }
    }

    private void openSessions() {
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle("Sinema - " + film.title() + " seansları");
        stage.setScene(new Scene(new ScreeningView(user, film), 1100, 760));
    }

    private void showCatalog() {
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle("Sinema - Film kataloğu");
        stage.setScene(new Scene(new FilmCatalogView(user), 1100, 760));
    }
}
