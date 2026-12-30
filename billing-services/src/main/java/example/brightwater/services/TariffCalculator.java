package example.brightwater.services;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Business tier: the tariff bands. */
public final class TariffCalculator {

    private static final BigDecimal FIRST_BAND = new BigDecimal("10");
    private static final BigDecimal SECOND_BAND = new BigDecimal("30");
    private static final BigDecimal LOW = new BigDecimal("1.20");
    private static final BigDecimal MIDDLE = new BigDecimal("1.85");
    private static final BigDecimal HIGH = new BigDecimal("2.60");
    private static final BigDecimal STANDING_CHARGE = new BigDecimal("6.50");

    private TariffCalculator() {
    }

    public static BigDecimal amount(BigDecimal cubicMetres) {
        if (cubicMetres.signum() < 0) {
            throw new IllegalArgumentException("A reading cannot be negative.");
        }
        BigDecimal low = cubicMetres.min(FIRST_BAND);
        BigDecimal middle = cubicMetres.min(SECOND_BAND).subtract(FIRST_BAND).max(BigDecimal.ZERO);
        BigDecimal high = cubicMetres.subtract(SECOND_BAND).max(BigDecimal.ZERO);
        return STANDING_CHARGE.add(low.multiply(LOW)).add(middle.multiply(MIDDLE)).add(high.multiply(HIGH))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
