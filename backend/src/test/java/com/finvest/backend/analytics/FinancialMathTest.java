package com.finvest.backend.analytics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Expected values were computed independently with numpy on the real portfomax sample data
 * (portfolio_performance, Apr-Sep 2026) and holdings.
 */
class FinancialMathTest {
    private static final double EPS = 1e-6;
    private static final double[] VALUES = {1080000, 1120000, 1100000, 1160000, 1200000, 1245000};

    @Test
    void simpleReturnsMatchHandCalculation() {
        double[] r = FinancialMath.simpleReturns(VALUES);
        assertArrayEquals(new double[]{0.037037, -0.017857, 0.054545, 0.034483, 0.0375}, r, 1e-6);
    }

    @Test
    void cumulativeReturnLinksGeometrically() {
        assertEquals(0.152778, FinancialMath.cumulativeReturn(FinancialMath.simpleReturns(VALUES)), EPS);
        // Linked return must equal last/first - 1 when there are no cash flows
        assertEquals(1245000.0 / 1080000.0 - 1, FinancialMath.cumulativeReturn(FinancialMath.simpleReturns(VALUES)), 1e-12);
    }

    @Test
    void volatilityUsesSampleStdDevAndSqrtTime() {
        double[] r = FinancialMath.simpleReturns(VALUES);
        assertEquals(0.027454, FinancialMath.sampleStdDev(r), EPS);
        assertEquals(0.095105, FinancialMath.annualizedVolatility(r, 12), EPS);
        assertTrue(Double.isNaN(FinancialMath.sampleStdDev(new double[]{0.01})), "needs 2+ points");
    }

    @Test
    void maxDrawdownIsPeakToTrough() {
        // Peak 1,120,000 (May) -> trough 1,100,000 (Jun) = 1.7857%
        assertEquals(0.017857, FinancialMath.maxDrawdown(VALUES), EPS);
        assertEquals(0.0, FinancialMath.maxDrawdown(new double[]{1, 2, 3}), EPS);
        assertEquals(0.5, FinancialMath.maxDrawdown(new double[]{100, 200, 100, 150}), EPS);
    }

    @Test
    void historicalVarUsesInterpolatedQuantileAndSqrtHorizon() {
        double[] r = FinancialMath.simpleReturns(VALUES);
        assertEquals(-0.007389, FinancialMath.quantile(r, 0.05), EPS);
        assertEquals(0.007389, FinancialMath.historicalVaR(r, 0.95, 1), EPS);
        assertEquals(0.014778, FinancialMath.historicalVaR(r, 0.95, 4), EPS);
        assertEquals(0.0, FinancialMath.historicalVaR(new double[]{0.01, 0.02, 0.03}, 0.95, 1), EPS, "all gains -> no loss");
    }

    @Test
    void sharpeRatioAnnualises() {
        double[] r = FinancialMath.simpleReturns(VALUES);
        assertEquals(2.993538, FinancialMath.sharpeRatio(r, 0.065, 12), EPS);
    }

    @Test
    void herfindahlOnRealHoldings() {
        // RELIANCE 53000, TCS 34500, INFY 24300, HDFCBANK 43000
        assertEquals(0.268695, FinancialMath.herfindahl(new double[]{53000, 34500, 24300, 43000}), EPS);
        assertEquals(0.25, FinancialMath.herfindahl(new double[]{1, 1, 1, 1}), EPS);
        assertEquals(1.0, FinancialMath.herfindahl(new double[]{5}), EPS);
    }

    @Test
    void betaIsCovarianceOverVariance() {
        double[] r = FinancialMath.simpleReturns(VALUES);
        assertEquals(1.428401, FinancialMath.beta(r, new double[]{0.01, -0.02, 0.03, 0.015, 0.02}), EPS);
        assertEquals(1.0, FinancialMath.beta(new double[]{0.01, 0.02, -0.01}, new double[]{0.01, 0.02, -0.01}), EPS);
    }

    @Test
    void timeWeightedReturnRemovesDeposits() {
        // A 50,000 deposit between Jun and Jul snapshots: Jul return drops from 5.45% to 0.91%
        double[] flows = {0, 0, 0, 50000, 0, 0};
        double[] r = FinancialMath.timeWeightedReturns(VALUES, flows);
        assertEquals(0.009091, r[2], EPS);
        assertEquals(0.037037, r[0], EPS);
    }

    @Test
    void periodsPerYearFromGap() {
        assertEquals(252, FinancialMath.periodsPerYearFromMedianGap(1));
        assertEquals(52, FinancialMath.periodsPerYearFromMedianGap(7));
        assertEquals(12, FinancialMath.periodsPerYearFromMedianGap(30));
        assertEquals(4, FinancialMath.periodsPerYearFromMedianGap(91));
        assertEquals(1, FinancialMath.periodsPerYearFromMedianGap(365));
    }
}
