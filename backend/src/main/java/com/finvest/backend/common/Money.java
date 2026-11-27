package com.finvest.backend.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {
    private Money() {
    }

    public static BigDecimal of(BigDecimal v) {
        return v == null ? null : v.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    /** a / b as a percentage with 4 decimals, or null if b is zero. */
    public static BigDecimal pct(BigDecimal a, BigDecimal b) {
        if (a == null || b == null || b.signum() == 0) return null;
        return a.multiply(BigDecimal.valueOf(100)).divide(b, 4, RoundingMode.HALF_UP);
    }

    /** Round a double to 4 decimals for JSON, keeping null for NaN/Infinity. */
    public static Double r4(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        return Math.round(v * 10000.0) / 10000.0;
    }

    /** Fraction to percent rounded to 4 decimals (0.0123 -> 1.23). */
    public static Double pct4(double fraction) {
        return r4(fraction * 100.0);
    }
}
