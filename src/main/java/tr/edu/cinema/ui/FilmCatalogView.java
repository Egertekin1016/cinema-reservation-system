package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.Film;
import tr.edu.cinema.repository.FilmRepository;
import tr.edu.cinema.repository.FavoriteRepository;

import java.io.InputStream;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class FilmCatalogView extends BorderPane {

    private final FilmRepository repository = new FilmRepository();
    private final FavoriteRepository favoriteRepository =
            new FavoriteRepository();
    private final AppUser user;
    private final FlowPane filmCards = new FlowPane();
    private final Label message = new Label();
    private Set<Long> favoriteFilmIds = Set.of();
    private boolean showingFavorites;

    public FilmCatalogView(AppUser user) {
        this.user = user;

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

        Button dashboardButton = new Button("Kontrol paneli");
        dashboardButton.getStyleClass().add("cinema-secondary-button");
        dashboardButton.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - " + user.roleName());
            stage.setScene(new Scene(new DashboardView(user), 1100, 760));
        });

        HBox topBar = new HBox(
                16, brand, account, dashboardButton
        );
        topBar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        topBar.getStyleClass().add("cinema-topbar");
        topBar.setPadding(new Insets(0, 0, 18, 0));
        setTop(topBar);

        Label eyebrow = new Label("SİNEMA  /  FİLMLER");
        eyebrow.getStyleClass().add("cinema-brand");

        Label heading = new Label("Filmini seç");
        heading.getStyleClass().add("cinema-heading");

        Label subtitle = new Label(
                "Afişleri incele, favorilerini kaydet ve uygun seanslara göz at."
        );
        subtitle.getStyleClass().add("cinema-subtitle");

        Button allFilmsButton = new Button("Tüm filmler");
        Button favoritesButton = new Button("♥ Favorilerim");
        allFilmsButton.getStyleClass().add("cinema-secondary-button");
        favoritesButton.getStyleClass().add("cinema-secondary-button");
        allFilmsButton.setOnAction(event -> {
            showingFavorites = false;
            loadFilms();
        });
        favoritesButton.setOnAction(event -> {
            showingFavorites = true;
            loadFilms();
        });
        HBox filters = new HBox(10, allFilmsButton, favoritesButton);
        filters.setAlignment(Pos.CENTER_LEFT);

        VBox intro = new VBox(8, eyebrow, heading, subtitle, filters);
        intro.setPadding(new Insets(20, 0, 18, 0));

        filmCards.setHgap(18);
        filmCards.setVgap(18);
        filmCards.setPrefWrapLength(950);

        ScrollPane scrollPane = new ScrollPane(filmCards);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("cinema-scroll-pane");

        message.getStyleClass().add("cinema-status");

        VBox content = new VBox(12, intro, scrollPane, message);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        setCenter(content);

        loadFilms();
    }

    private void loadFilms() {
        filmCards.getChildren().clear();

        try {
            favoriteFilmIds = favoriteRepository.findFilmIds(user.userId());
            List<Film> films = repository.findAll().stream()
                    .filter(Film::active)
                    .filter(film -> !showingFavorites
                            || favoriteFilmIds.contains(film.filmId()))
                    .toList();

            if (films.isEmpty()) {
                message.setText(showingFavorites
                        ? "Henüz favori filmin yok. Beğendiklerini favoriye ekleyebilirsin."
                        : "Şu anda gösterimde film bulunmuyor.");
                return;
            }

            for (Film film : films) {
                filmCards.getChildren().add(createFilmCard(
                        film, favoriteFilmIds.contains(film.filmId())));
            }

            message.setText(films.size() + " film listelendi.");
        } catch (SQLException ex) {
            message.setText(
                    "Filmler yüklenemedi: " + ex.getMessage()
            );
        }
    }

    private VBox createFilmCard(Film film, boolean isFavorite) {
        StackPane posterFrame = new StackPane();
        posterFrame.getStyleClass().add("film-poster-frame");
        posterFrame.setPrefSize(210, 290);
        posterFrame.setMinSize(210, 290);
        posterFrame.setMaxSize(210, 290);

        boolean imageLoaded = addPosterImage(posterFrame, film);

        if (!imageLoaded) {
            Label placeholder = new Label("AFİŞ EKLENMEMİŞ");
            placeholder.getStyleClass().add("film-poster-placeholder");
            posterFrame.getChildren().add(placeholder);
        }

        Label ageRating = new Label(
                film.ageRating() == null ? "GENEL" : film.ageRating()
        );
        ageRating.getStyleClass().add("film-age-badge");
        StackPane.setAlignment(ageRating, Pos.TOP_LEFT);
        StackPane.setMargin(ageRating, new Insets(10));
        posterFrame.getChildren().add(ageRating);

        Label title = new Label(film.title());
        title.setWrapText(true);
        title.setStyle(
                "-fx-text-fill: #f5f5ef; -fx-font-size: 17px; " +
                        "-fx-font-weight: bold;"
        );

        String details = film.durationMinutes() + " dk";
        if (film.releaseDate() != null) {
            details += "  ·  " + film.releaseDate().getYear();
        }

        Label metadata = new Label(details);
        metadata.getStyleClass().add("cinema-subtitle");

        Button sessionsButton = new Button("Seansları gör");
        sessionsButton.getStyleClass().add("cinema-primary-button");
        sessionsButton.setMaxWidth(Double.MAX_VALUE);
        sessionsButton.setOnAction(event -> openFilmSessions(film));

        Button detailsButton = new Button("Film detayı");
        detailsButton.getStyleClass().add("cinema-secondary-button");
        detailsButton.setOnAction(event -> openFilmDetails(film));

        Button favoriteButton = new Button(isFavorite
                ? "♥ Favorilerimde" : "♡ Favoriye ekle");
        favoriteButton.getStyleClass().add("cinema-secondary-button");
        favoriteButton.setMaxWidth(Double.MAX_VALUE);
        favoriteButton.setOnAction(event -> toggleFavorite(film));

        VBox card = new VBox(10, posterFrame, title, metadata,
                detailsButton, sessionsButton, favoriteButton);
        card.getStyleClass().add("film-catalog-card");
        card.setPrefWidth(238);
        return card;
    }

    private void toggleFavorite(Film film) {
        try {
            if (favoriteFilmIds.contains(film.filmId())) {
                favoriteRepository.remove(user.userId(), film.filmId());
            } else {
                favoriteRepository.add(user.userId(), film.filmId());
            }
            loadFilms();
        } catch (SQLException ex) {
            new Alert(Alert.AlertType.ERROR,
                    "Favori güncellenemedi: " + ex.getMessage()).showAndWait();
        }
    }

    private boolean addPosterImage(StackPane posterFrame, Film film) {
        String posterPath = film.posterPath();

        if (posterPath == null || posterPath.isBlank()) {
            return false;
        }

        try (InputStream stream =
                     getClass().getResourceAsStream(posterPath)) {
            if (stream == null) {
                return false;
            }

            Image image = new Image(stream);
            if (image.isError()) {
                return false;
            }

            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(210);
            imageView.setFitHeight(290);
            imageView.setPreserveRatio(false);
            posterFrame.getChildren().add(imageView);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private void openFilmSessions(Film film) {
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle("Sinema - " + film.title() + " seansları");
        stage.setScene(new Scene(
                new ScreeningView(user, film),
                1100,
                760
        ));
    }

    private void openFilmDetails(Film film) {
        Stage stage = (Stage) getScene().getWindow();
        stage.setTitle("Sinema - " + film.title());
        stage.setScene(new Scene(
                new FilmDetailView(user, film), 1100, 760));
    }
}
