package tr.edu.cinema.model;

public record SeatOption(
        long seatId,
        String rowLabel,
        int seatNumber,
        boolean accessible
) {
    public String displayName() {
        String name = rowLabel + seatNumber;

        if (accessible) {
            return name + " · Erişilebilir";
        }

        return name;
    }
}