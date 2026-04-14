package org.optaplanner.core.impl.score.director;

import java.util.Locale;

/**
 * Statistics about the size of a planning problem.
 * <p>
 * The problem scale is represented in logarithmic form (base 10) to avoid overflow
 * for large problems. For example, a problem scale of 169.9 means approximately
 * 10^169.9 possible solutions.
 * <p>
 * This allows representing astronomically large numbers that would overflow
 * {@code long} (max ~9.2 × 10^18) while remaining human-readable.
 */
public class ProblemSizeStatistics {

    private static final double SMALL_PROBLEM_THRESHOLD = 15.0;
    private static final double LARGE_PROBLEM_THRESHOLD = 308.0;

    private final long entityCount;
    private final long variableCount;
    private final long approximateValueCount;
    private final double problemScaleLog;

    /**
     * Creates a new problem size statistics instance.
     *
     * @param entityCount the number of planning entities (must be {@code >= 0})
     * @param variableCount the number of planning variables (must be {@code >= 0})
     * @param approximateValueCount the approximate number of distinct values (must be {@code >= 0})
     * @param problemScaleLog the logarithm (base 10) of the problem scale
     */
    public ProblemSizeStatistics(long entityCount, long variableCount,
            long approximateValueCount, double problemScaleLog) {
        this.entityCount = entityCount;
        this.variableCount = variableCount;
        this.approximateValueCount = approximateValueCount;
        this.problemScaleLog = problemScaleLog;
    }

    /**
     * Returns the number of planning entities.
     *
     * @return the entity count (never negative)
     */
    public long getEntityCount() {
        return entityCount;
    }

    /**
     * Returns the number of genuine planning variables.
     *
     * @return the variable count (never negative)
     */
    public long getVariableCount() {
        return variableCount;
    }

    /**
     * Returns the approximate number of distinct planning values across all value ranges.
     *
     * @return the approximate value count (never negative)
     */
    public long getApproximateValueCount() {
        return approximateValueCount;
    }

    /**
     * Returns the logarithm (base 10) of the approximate problem scale.
     * <p>
     * For example, a value of 169.9 means the problem has approximately 10^169.9
     * possible solutions.
     *
     * @return the problem scale as log10, or {@link Double#NEGATIVE_INFINITY} for empty problems
     */
    public double getProblemScale() {
        return problemScaleLog;
    }

    /**
     * Returns the problem scale log as a fixed-point long integer.
     * <p>
     * This multiplies the logarithmic value by 1,000,000 to preserve precision
     * in a long type. For example, 169.9 becomes 169900000.
     *
     * @return the problem scale log scaled by 1,000,000
     */
    public long approximateProblemScaleLogAsFixedPointLong() {
        return Math.round(problemScaleLog * 1_000_000.0);
    }

    /**
     * Returns a human-readable string representation of the problem scale.
     * <p>
     * The formatting adapts to the magnitude:
     * <ul>
     * <li>Small problems (scale {@literal <} 10^15): formatted number like "100,000"</li>
     * <li>Medium problems (10^15 {@literal <=} scale {@literal <} 10^308): scientific notation like "1.23457 × 10^169"</li>
     * <li>Huge problems (scale {@literal >=} 10^308): logarithmic form like "10^500"</li>
     * <li>Empty problem: "0"</li>
     * </ul>
     *
     * @return the formatted problem scale string
     */
    public String approximateProblemScaleAsFormattedString() {
        if (problemScaleLog == Double.NEGATIVE_INFINITY
                || problemScaleLog == Double.POSITIVE_INFINITY
                || Double.isNaN(problemScaleLog)) {
            return "0";
        }

        if (problemScaleLog == 0.0) {
            return "1";
        }

        if (problemScaleLog < SMALL_PROBLEM_THRESHOLD) {
            // Small enough to show the actual number
            long actualScale = Math.round(Math.pow(10, problemScaleLog));
            return String.format(Locale.US, "%,d", actualScale);
        }

        if (problemScaleLog < LARGE_PROBLEM_THRESHOLD) {
            // Scientific notation: "1.23457 × 10^169"
            long exponent = (long) Math.floor(problemScaleLog);
            double mantissa = Math.pow(10, problemScaleLog - exponent);
            return String.format(Locale.US, "%.5f × 10^%d", mantissa, exponent);
        }

        // Too large for scientific notation, show as 10^N
        return "10^" + (long) problemScaleLog;
    }

    @Override
    public String toString() {
        return "ProblemSizeStatistics{" +
                "entities=" + entityCount +
                ", variables=" + variableCount +
                ", values=" + approximateValueCount +
                ", problemScale=10^" + String.format("%.1f", problemScaleLog) +
                '}';
    }
}
