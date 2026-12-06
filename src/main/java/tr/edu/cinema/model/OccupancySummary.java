package tr.edu.cinema.model;

public record OccupancySummary(
        long upcomingScreenings,
        long totalSeats,
        long reservedSeats
) {
    public double occupancyPercent() {
        return totalSeats == 0 ? 0 : reservedSeats * 100.0 / totalSeats;
    }
}
