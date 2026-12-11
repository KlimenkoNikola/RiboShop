package ba.riboshop.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PriceCalculatorTest {

    @Test
    void appliesPercentAndAmount() {
        BigDecimal price = PriceCalculator.effective(
                new BigDecimal("100"),
                new BigDecimal("10"),
                new BigDecimal("5"),
                null,
                null,
                Instant.parse("2026-06-01T00:00:00Z")
        );
        assertEquals(new BigDecimal("85.00"), price);
    }

    @Test
    void ignoresDiscountOutsideWindow() {
        Instant now = Instant.parse("2026-06-01T00:00:00Z");
        assertFalse(PriceCalculator.discountActive(
                new BigDecimal("20"),
                BigDecimal.ZERO,
                Instant.parse("2026-07-01T00:00:00Z"),
                null,
                now
        ));
        assertEquals(new BigDecimal("50.00"), PriceCalculator.effective(
                new BigDecimal("50"),
                new BigDecimal("20"),
                BigDecimal.ZERO,
                Instant.parse("2026-07-01T00:00:00Z"),
                null,
                now
        ));
    }
}
