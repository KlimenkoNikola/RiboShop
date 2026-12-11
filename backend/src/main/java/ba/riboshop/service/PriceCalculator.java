package ba.riboshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

public final class PriceCalculator {
    private PriceCalculator() {
    }

    public static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    public static boolean discountActive(BigDecimal percent, BigDecimal amount, Instant starts, Instant ends, Instant now) {
        BigDecimal pct = percent == null ? BigDecimal.ZERO : percent;
        BigDecimal amt = amount == null ? BigDecimal.ZERO : amount;
        if (pct.signum() <= 0 && amt.signum() <= 0) {
            return false;
        }
        if (starts != null && now.isBefore(starts)) {
            return false;
        }
        return ends == null || !now.isAfter(ends);
    }

    public static BigDecimal effective(BigDecimal price, BigDecimal percent, BigDecimal amount, Instant starts, Instant ends, Instant now) {
        BigDecimal base = money(price);
        if (!discountActive(percent, amount, starts, ends, now)) {
            return base;
        }
        BigDecimal pct = percent == null ? BigDecimal.ZERO : percent;
        BigDecimal amt = money(amount);
        BigDecimal afterPercent = base.subtract(base.multiply(pct).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
        return money(afterPercent.subtract(amt).max(BigDecimal.ZERO));
    }
}
