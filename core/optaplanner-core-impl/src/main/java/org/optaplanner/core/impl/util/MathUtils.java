package org.optaplanner.core.impl.util;

/**
 * Mathematical utility methods for problem scale calculation.
 */
public final class MathUtils {

    /** Precision for logarithmic calculations. */
    public static final long LOG_PRECISION = 1000L;

    private MathUtils() {
    }

    /**
     * Returns the logarithm of the given value in the given base.
     */
    public static double getLogInBase(double base, double value) {
        return Math.log(value) / Math.log(base);
    }

}
