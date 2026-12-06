package tr.edu.cinema.model;

public record SeatMapSeat(
        long seatId,
        String rowLabel,
        int seatNumber,
        boolean accessible,
        boolean available
) {
    public String displayName() {
        String name = rowLabel + seatNumber;

        if (accessible) {
            return name + " · Erişilebilir";
        }

        return name;
    }
}