package tr.edu.cinema.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.DailySales;
import tr.edu.cinema.model.OccupancySummary;
import tr.edu.cinema.model.PopularFilm;
import tr.edu.cinema.repository.ReportRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ReportView extends BorderPane {

    private static final DateTimeFormatter DAY_LABEL =
            DateTimeFormatter.ofPattern("dd.MM", Locale.forLanguageTag("tr-TR"));
    private final AppUser user;
    private final ReportRepository repository = new ReportRepository();
    private final FlowPane metrics = new FlowPane(12, 12);
    private final Label status = new Label();
    private final BarChart<String, Number> ticketChart = createChart();
    private final TableView<PopularFilm> popularFilms = createFilmTable();

    public ReportView(AppUser user) {
        this.user = user;
        getStylesheets().add(
                getClass().getResource("/styles/cinema.css").toExternalForm());
        getStyleClass().add("cinema-page");
        setPadding(new Insets(24));
        setTop(createHeader());
        setCenter(createContent());
        loadReport();
    }

    private HBox createHeader() {
        Label brand = new Label("CINEMA");
        brand.getStyleClass().add("cinema-brand");
        Button back = new Button("Kontrol paneli");
        back.getStyleClass().add("cinema-secondary-button");
        back.setOnAction(event -> {
            Stage stage = (Stage) getScene().getWindow();
            stage.setTitle("Sinema - " + user.roleName());
            stage.setScene(new Scene(new DashboardView(user), 1100, 760));
        });
        Button refresh = new Button("Raporu yenile");
        refresh.getStyleClass().add("cinema-primary-button");
        refresh.setOnAction(event -> loadReport());
        HBox row = new HBox(16, brand, back, refresh);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brand, Priority.ALWAYS);
        row.getStyleClass().add("cinema-topbar");
        row.setPadding(new Insets(0, 0, 18, 0));
        return row;
    }

    private ScrollPane createContent() {
        Label eyebrow = new Label("CINEMA  /  ANALİZ");
        eyebrow.getStyleClass().add("cinema-brand");
        Label title = new Label("Yönetici raporları");
        title.getStyleClass().add("cinema-heading");
        Label subtitle = new Label(
                "Bilet satışlarını, popüler filmleri ve yaklaşan seans doluluğunu incele.");
        subtitle.getStyleClass().add("cinema-subtitle");
        VBox intro = new VBox(7, eyebrow, title, subtitle);
        intro.setPadding(new Insets(18, 0, 12, 0));

        ticketChart.setPrefHeight(330);
        popularFilms.setPrefHeight(330);
        VBox chartCard = section("Son 7 gündeki bilet satışları", ticketChart);
        VBox tableCard = section("En çok bilet satılan filmler", popularFilms);
        status.getStyleClass().add("cinema-status");
        VBox content = new VBox(16, intro, metrics, chartCard, tableCard, status);
        content.setPadding(new Insets(4, 0, 18, 0));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("cinema-scroll-pane");
        return scroll;
    }

    private VBox section(String titleText, javafx.scene.Node child) {
        Label title = new Label(titleText);
        title.getStyleClass().add("screening-row-title");
        VBox card = new VBox(12, title, child);
        card.getStyleClass().add("cinema-panel");
        return card;
    }

    private BarChart<String, Number> createChart() {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Tarih");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Satılan bilet");
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.getStyleClass().add("report-chart");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setTitle("Günlük satış adedi");
        return chart;
    }

    private TableView<PopularFilm> createFilmTable() {
        TableView<PopularFilm> table = new TableView<>();
        table.getStyleClass().add("cinema-table");
        TableColumn<PopularFilm, String> title = new TableColumn<>("Film");
        title.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().title()));
        TableColumn<PopularFilm, String> tickets = new TableColumn<>("Bilet sayısı");
        tickets.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                Long.toString(data.getValue().ticketCount())));
        TableColumn<PopularFilm, String> revenue = new TableColumn<>("Gelir");
        revenue.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                formatMoney(data.getValue().revenue()) + " TL"));
        title.setPrefWidth(420);
        tickets.setPrefWidth(150);
        revenue.setPrefWidth(180);
        table.getColumns().addAll(title, tickets, revenue);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        return table;
    }

    private void loadReport() {
        try {
            List<DailySales> daily = repository.findDailySales();
            List<PopularFilm> films = repository.findPopularFilms();
            OccupancySummary occupancy = repository.findUpcomingOccupancy();
            long tickets = daily.stream().mapToLong(DailySales::ticketCount).sum();
            BigDecimal revenue = daily.stream().map(DailySales::revenue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            metrics.getChildren().setAll(
                    metric("Son 7 gün bilet", Long.toString(tickets)),
                    metric("Son 7 gün gelir", formatMoney(revenue) + " TL"),
                    metric("Yaklaşan 10 gün seans", Long.toString(
                            occupancy.upcomingScreenings())),
                    metric("Koltuk doluluğu", String.format(Locale.forLanguageTag("tr-TR"),
                            "%.1f%%", occupancy.occupancyPercent())));

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (DailySales row : daily) {
                series.getData().add(new XYChart.Data<>(
                        DAY_LABEL.format(row.date()), row.ticketCount()));
            }
            ticketChart.getData().setAll(series);
            popularFilms.setItems(FXCollections.observableArrayList(films));
            status.setText("Rapor güncellendi.");
        } catch (SQLException ex) {
            status.setText("Rapor yüklenemedi: " + ex.getMessage());
        }
    }

    private VBox metric(String title, String value) {
        Label heading = new Label(title);
        heading.getStyleClass().add("cinema-subtitle");
        Label number = new Label(value);
        number.getStyleClass().add("cinema-heading");
        VBox card = new VBox(8, heading, number);
        card.getStyleClass().add("cinema-panel");
        card.setPrefWidth(245);
        return card;
    }

    private String formatMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
