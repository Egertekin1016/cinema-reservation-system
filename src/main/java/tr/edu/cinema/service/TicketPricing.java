package tr.edu.cinema.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class TicketPricing {
    public static final int WEDNESDAY_DISCOUNT_PERCENT = 20;
    private static final ZoneId CINEMA_ZONE = ZoneId.of("Europe/Istanbul");

    private TicketPricing() { }

    public static boolean isWednesday(OffsetDateTime startsAt) {
        return startsAt.atZoneSameInstant(CINEMA_ZONE).getDayOfWeek()
                == DayOfWeek.WEDNESDAY;
    }

    public static BigDecimal discountedPrice(BigDecimal basePrice,
                                              OffsetDateTime startsAt) {
        if (!isWednesday(startsAt)) return basePrice.setScale(2, RoundingMode.HALF_UP);
        return basePrice.multiply(BigDecimal.valueOf(80))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal discountAmount(BigDecimal basePrice,
                                             OffsetDateTime startsAt) {
        return basePrice.subtract(discountedPrice(basePrice, startsAt));
    }
}
