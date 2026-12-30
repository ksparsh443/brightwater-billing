package example.brightwater.services;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;

import org.junit.Test;

public class TariffCalculatorTest {

    @Test
    public void chargesOnlyTheStandingChargeForNoWater() {
        assertEquals(new BigDecimal("6.50"), TariffCalculator.amount(BigDecimal.ZERO));
    }

    @Test
    public void chargesTheLowestRateForTheFirstTenCubicMetres() {
        assertEquals(new BigDecimal("18.50"), TariffCalculator.amount(new BigDecimal("10")));
    }

    @Test
    public void chargesTheMiddleRateBetweenTenAndThirty() {
        assertEquals(new BigDecimal("37.00"), TariffCalculator.amount(new BigDecimal("20")));
    }

    @Test
    public void chargesTheHighestRateAboveThirty() {
        assertEquals(new BigDecimal("81.50"), TariffCalculator.amount(new BigDecimal("40")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesANegativeReading() {
        TariffCalculator.amount(new BigDecimal("-1"));
    }
}
