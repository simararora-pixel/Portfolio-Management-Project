package com.finvest.backend.analytics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Pure financial calculations. No Spring, no database: every method takes plain
 * numbers so it can be unit-tested against hand-worked examples.
 *
 * Conventions used everywhere in FinVest:
 *  - Returns are simple (arithmetic) period returns:  r_t = V_t / V_(t-1) - 1
 *  - Returns are fractions (0.05 = 5%). Converting to % happens in the API layer.
 *  - Volatility is the SAMPLE standard deviation (n - 1) of period returns.
 *  - Annualisation: volatility x sqrt(periodsPerYear), mean x periodsPerYear.
 *  - Historical VaR is reported as a positive loss fraction.
 */
public final class FinancialMath {

    private FinancialMath() {
    }

    /** Simple returns between consecutive values. Pairs with a non-positive start value are skipped. */
    public static double[] simpleReturns(double[] values) {
        List<Double> out = new ArrayList<>();
        for (int i = 1; i < values.length; i++) {
            if (values[i - 1] > 0) {
                out.add(values[i] / values[i - 1] - 1.0);
            }
        }
        return out.stream().mapToDouble(Double::doubleValue).toArray();
    }

    /**
     * Cash-flow-adjusted (time-weighted) period returns.
     * flows[i] = net external cash added between snapshot i-1 and i (deposits positive,
     * withdrawals negative). Assumes flows arrive at the END of the period, so
     * r_i = (V_i - CF_i) / V_(i-1) - 1. flows[0] is ignored.
     */
    public static double[] timeWeightedReturns(double[] values, double[] flows) {
        if (flows == null || flows.length != values.length) {
            return simpleReturns(values);
        }
        List<Double> out = new ArrayList<>();
        for (int i = 1; i < values.length; i++) {
            if (values[i - 1] > 0) {
                out.add((values[i] - flows[i]) / values[i - 1] - 1.0);
            }
        }
        return out.stream().mapToDouble(Double::doubleValue).toArray();
    }

    /** Geometric linking: (1+r1)(1+r2)...(1+rn) - 1 */
    public static double cumulativeReturn(double[] returns) {
        double growth = 1.0;
        for (double r : returns) {
            growth *= (1.0 + r);
        }
        return growth - 1.0;
    }

    public static double mean(double[] x) {
        if (x.length == 0) return Double.NaN;
        double s = 0;
        for (double v : x) s += v;
        return s / x.length;
    }

    /** Sample standard deviation (divides by n - 1). NaN if fewer than 2 points. */
    public static double sampleStdDev(double[] x) {
        if (x.length < 2) return Double.NaN;
        double m = mean(x);
        double ss = 0;
        for (double v : x) ss += (v - m) * (v - m);
        return Math.sqrt(ss / (x.length - 1));
    }

    public static double annualizedVolatility(double[] returns, double periodsPerYear) {
        return sampleStdDev(returns) * Math.sqrt(periodsPerYear);
    }

    /**
     * Maximum drawdown of a value (or wealth-index) series, as a POSITIVE fraction.
     * 0.0 means the series never fell below a previous peak.
     */
    public static double maxDrawdown(double[] values) {
        double peak = Double.NEGATIVE_INFINITY;
        double maxDd = 0.0;
        for (double v : values) {
            if (v > peak) peak = v;
            if (peak > 0) {
                double dd = (peak - v) / peak;
                if (dd > maxDd) maxDd = dd;
            }
        }
        return maxDd;
    }

    /** Wealth index starting at 1.0 built from returns (used for drawdown of TWR returns). */
    public static double[] wealthIndex(double[] returns) {
        double[] w = new double[returns.length + 1];
        w[0] = 1.0;
        for (int i = 0; i < returns.length; i++) {
            w[i + 1] = w[i] * (1.0 + returns[i]);
        }
        return w;
    }

    /**
     * Linear-interpolated quantile (same as Excel PERCENTILE.INC / numpy default).
     * p in [0, 1].
     */
    public static double quantile(double[] x, double p) {
        if (x.length == 0) return Double.NaN;
        double[] s = x.clone();
        Arrays.sort(s);
        double pos = p * (s.length - 1);
        int lo = (int) Math.floor(pos);
        int hi = (int) Math.ceil(pos);
        double frac = pos - lo;
        return s[lo] + (s[hi] - s[lo]) * frac;
    }

    /**
     * Historical Value at Risk as a positive loss fraction.
     * VaR = -quantile(returns, 1 - confidence), scaled by sqrt(horizonPeriods)
     * (square-root-of-time rule). Returns 0 if the quantile is a gain.
     */
    public static double historicalVaR(double[] returns, double confidence, int horizonPeriods) {
        double q = quantile(returns, 1.0 - confidence);
        double var = Math.max(0.0, -q);
        return var * Math.sqrt(Math.max(1, horizonPeriods));
    }

    /**
     * Annualised Sharpe ratio.
     * (mean periodic return x periodsPerYear - riskFreeAnnual) / (stdev x sqrt(periodsPerYear))
     */
    public static double sharpeRatio(double[] returns, double riskFreeAnnual, double periodsPerYear) {
        double vol = annualizedVolatility(returns, periodsPerYear);
        if (!(vol > 0)) return Double.NaN;
        double annualMean = mean(returns) * periodsPerYear;
        return (annualMean - riskFreeAnnual) / vol;
    }

    /** Herfindahl-Hirschman Index on weights (fractions that should sum to 1). Range (0, 1]. */
    public static double herfindahl(double[] weights) {
        double total = 0;
        for (double w : weights) total += w;
        if (total <= 0) return Double.NaN;
        double h = 0;
        for (double w : weights) {
            double n = w / total;
            h += n * n;
        }
        return h;
    }

    /** Sample covariance (n - 1). Arrays must be the same length. */
    public static double covariance(double[] a, double[] b) {
        if (a.length != b.length || a.length < 2) return Double.NaN;
        double ma = mean(a), mb = mean(b), s = 0;
        for (int i = 0; i < a.length; i++) s += (a[i] - ma) * (b[i] - mb);
        return s / (a.length - 1);
    }

    /** Beta = Cov(portfolio, benchmark) / Var(benchmark). */
    public static double beta(double[] portfolioReturns, double[] benchmarkReturns) {
        double var = covariance(benchmarkReturns, benchmarkReturns);
        if (!(var > 0)) return Double.NaN;
        return covariance(portfolioReturns, benchmarkReturns) / var;
    }

    /**
     * Guess how many observations per year a dated series has, from the median gap
     * between dates (in days). Daily trading data ~252, weekly 52, monthly 12, quarterly 4.
     */
    public static double periodsPerYearFromMedianGap(double medianGapDays) {
        if (medianGapDays <= 4) return 252;
        if (medianGapDays <= 10) return 52;
        if (medianGapDays <= 45) return 12;
        if (medianGapDays <= 120) return 4;
        return 1;
    }

    public static String periodLabel(double periodsPerYear) {
        if (periodsPerYear >= 252) return "daily";
        if (periodsPerYear >= 52) return "weekly";
        if (periodsPerYear >= 12) return "monthly";
        if (periodsPerYear >= 4) return "quarterly";
        return "yearly";
    }

    public static double median(double[] x) {
        return quantile(x, 0.5);
    }
}
