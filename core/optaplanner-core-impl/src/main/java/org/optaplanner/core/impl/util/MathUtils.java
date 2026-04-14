package org.optaplanner.core.impl.util;

import org.apache.commons.math3.util.CombinatoricsUtils;

public class MathUtils {
    public static final long LOG_PRECISION = 1_000_000L;

    private MathUtils() {
    }

    /**
     * Calculates the scaled approximate log of the number of possible arrangements
     * when distributing items into partitions.
     * <p>
     * This uses the "Stars and Bars" combinatorial formula:
     * C(n + k - 1, k - 1) = (n + k - 1)! / ((k - 1)! * n!)
     * <p>
     * For list variables in constraint solving, this represents the number of ways
     * to distribute {@code listSize} values across {@code partitions} entities.
     *
     * @param scale the scaling factor (typically {@link #LOG_PRECISION})
     * @param base the logarithm base (typically 10)
     * @param listSize the number of items to distribute (must be {@code >= 0})
     * @param partitions the number of partitions/entities (must be {@code >= 1})
     * @return a value approximately equal to {@code scale * log_base(arrangements)},
     *         rounded to the nearest integer
     */
    public static long getPossibleArrangementsScaledApproximateLog(long scale, long base,
            int listSize, int partitions) {
        double result;
        if (listSize == 0 || partitions == 0) {
            // Only one way to divide an empty list, and the log of 1 is 0
            // Likewise, there is only 1 way to divide a list into 0 partitions
            // (since it is impossible to do)
            result = 0L;
        } else if (partitions <= 2) {
            // If it's a single partition, it's the same as the number of permutations.
            // If it's two partitions, it's the same as the number of permutations of a list of size
            // n + 1 (where we add an element to separate the two partitions)
            result = CombinatoricsUtils.factorialLog(listSize + partitions - 1);
        } else {
            // If it's n > 2 partitions, (listSize + partitions - 1)! will overcount by
            // a multiple of (partitions - 1)!
            result = CombinatoricsUtils.factorialLog(listSize + partitions - 1)
                    - CombinatoricsUtils.factorialLog(partitions - 1);
        }

        // Need to change base to use the given base
        return Math.round(scale * result / Math.log(base));
    }

    /**
     * Returns a scaled approximation of a log.
     *
     * @param scale what to scale the result by (typically a power of 10)
     * @param base the base of the logarithm
     * @param value the argument to the logarithm function
     * @return a value approximately equal to {@code scale * log_base(value)},
     *         rounded to the nearest integer
     */
    public static long getScaledApproximateLog(long scale, long base, long value) {
        return Math.round(scale * getLogInBase(base, value));
    }

    /**
     * Returns a scaled approximation of a log.
     *
     * @param scale what to scale the result by (typically a power of 10)
     * @param base the base of the logarithm
     * @param value the argument to the logarithm function
     * @return a value approximately equal to {@code scale * log_base(value)},
     *         rounded to the nearest integer
     */
    public static long getScaledApproximateLog(long scale, long base, double value) {
        return Math.round(scale * getLogInBase(base, value));
    }

    /**
     * Calculates the logarithm of a value in a specified base.
     *
     * @param base the base of the logarithm (must be {@code > 0} and {@code != 1})
     * @param value the argument (must be {@code > 0})
     * @return {@code log_base(value)}
     */
    public static double getLogInBase(double base, double value) {
        return Math.log(value) / Math.log(base);
    }

    /**
     * Calculates the speed (operations per second).
     *
     * @param count the number of operations completed
     * @param timeMillisSpent the time spent in milliseconds
     * @return operations per second
     */
    public static long getSpeed(long count, long timeMillisSpent) {
        // Avoid divide by zero exception on a fast CPU
        return count * 1000L / (timeMillisSpent == 0L ? 1L : timeMillisSpent);
    }
}
