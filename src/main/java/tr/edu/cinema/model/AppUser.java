package tr.edu.cinema.model;

public record AppUser(
        long userId,
        String fullName,
        String email,
        String roleName
) {
}