package tr.edu.cinema.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import tr.edu.cinema.model.SeatMapSeat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class SeatMapView extends VBox {

    private final VBox rowsBox = new VBox(8);
    private final Set<Long> selectedSeatIds = new LinkedHashSet<>();
    private List<SeatMapSeat> displayedSeats = List.of();

    public SeatMapView() {
        setSpacing(18);
        setPadding(new Insets(18));
        getStyleClass().add("seat-map-panel");

        Label screen = new Label("P E R D E");
        screen.getStyleClass().add("seat-screen-label");
        screen.setMaxWidth(Double.MAX_VALUE);
        screen.setAlignment(Pos.CENTER);

        Region topSpace = new Region();
        topSpace.setMinHeight(8);

        HBox legend = createLegend();

        getChildren().addAll(screen, topSpace, rowsBox, legend);
    }

    public void showSeats(List<SeatMapSeat> seats) {
        displayedSeats = List.copyOf(seats);
        rowsBox.getChildren().clear();
        selectedSeatIds.clear();

        Map<String, List<SeatMapSeat>> seatsByRow = new TreeMap<>();

        for (SeatMapSeat seat : seats) {
            seatsByRow
                    .computeIfAbsent(seat.rowLabel(), key -> new ArrayList<>())
                    .add(seat);
        }

        for (Map.Entry<String, List<SeatMapSeat>> entry : seatsByRow.entrySet()) {
            entry.getValue().sort(
                    (first, second) ->
                            Integer.compare(first.seatNumber(), second.seatNumber())
            );

            Label rowLabel = new Label(entry.getKey());
            rowLabel.getStyleClass().add("seat-row-label");
            rowLabel.setMinWidth(24);
            rowLabel.setAlignment(Pos.CENTER);

            HBox seatRow = new HBox(5);
            seatRow.setAlignment(Pos.CENTER);

            for (SeatMapSeat seat : entry.getValue()) {
                Button seatButton = new Button(
                        String.valueOf(seat.seatNumber())
                );
                seatButton.setPrefSize(38, 32);
                seatButton.setMinSize(38, 32);
                seatButton.setMaxSize(38, 32);

                if (seat.accessible()) {
                    seatButton.getStyleClass().add("seat-accessible");
                    seatButton.setTooltip(new Tooltip(
                            seat.displayName() + " · Erişilebilir koltuk"
                    ));
                } else {
                    seatButton.setTooltip(
                            new Tooltip(seat.displayName())
                    );
                }

                if (seat.available()) {
                    seatButton.getStyleClass().add("seat-available");
                    seatButton.setOnAction(event -> toggleSeat(
                            seatButton, seat.seatId()
                    ));
                } else {
                    seatButton.getStyleClass().add("seat-unavailable");
                    seatButton.setDisable(true);
                }

                if (seat.seatNumber() % 5 == 0) {
                    HBox.setMargin(seatButton, new Insets(0, 14, 0, 0));
                }

                seatRow.getChildren().add(seatButton);
            }

            HBox labeledRow = new HBox(8, rowLabel, seatRow, rowLabelCopy(entry.getKey()));
            labeledRow.setAlignment(Pos.CENTER);
            rowsBox.getChildren().add(labeledRow);
        }
    }

    public List<Long> selectedSeatIds() {
        return List.copyOf(selectedSeatIds);
    }
    public List<SeatMapSeat> selectedSeats() {
        return displayedSeats.stream()
                .filter(seat -> selectedSeatIds.contains(seat.seatId()))
                .toList();
    }

    private void toggleSeat(Button button, long seatId) {
        if (selectedSeatIds.contains(seatId)) {
            selectedSeatIds.remove(seatId);
            button.getStyleClass().remove("seat-selected");
            button.getStyleClass().add("seat-available");
        } else {
            selectedSeatIds.add(seatId);
            button.getStyleClass().remove("seat-available");
            button.getStyleClass().add("seat-selected");
        }
    }

    private Label rowLabelCopy(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("seat-row-label");
        label.setMinWidth(24);
        label.setAlignment(Pos.CENTER);
        return label;
    }

    private HBox createLegend() {
        HBox legend = new HBox(
                8,
                legendItem("seat-legend-available", "Boş"),
                legendItem("seat-legend-unavailable", "Dolu"),
                legendItem("seat-legend-selected", "Seçimin")
        );
        legend.setAlignment(Pos.CENTER);
        legend.setPadding(new Insets(10, 0, 0, 0));
        return legend;
    }

    private HBox legendItem(String colorClass, String text) {
        Region color = new Region();
        color.getStyleClass().add(colorClass);

        Label label = new Label(text);
        label.getStyleClass().add("seat-legend-label");

        HBox item = new HBox(6, color, label);
        item.setAlignment(Pos.CENTER);
        return item;
    }
}