package org.optaplanner.core.api.domain.valuerange;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.optaplanner.core.api.domain.variable.PlanningVariable;

/**
 * A ValueRange is a set of a values for a {@link PlanningVariable}.
 * These values might be stored in memory as a {@link Collection} (usually a {@link List} or {@link Set}),
 * but if the values are numbers, they can also be stored in memory by their bounds
 * to use less memory and provide more opportunities.
 * <p>
 * ValueRange is stateful.
 * Prefer using {@link CountableValueRange} (which extends this interface) whenever possible.
 * Implementations must be immutable.
 *
 * @see ValueRangeFactory
 * @see CountableValueRange
 */
public interface ValueRange<T> {

    /**
     * In a {@link CountableValueRange}, this must be consistent with {@link CountableValueRange#getSize()}.
     *
     * @return true if the range is empty
     */
    boolean isEmpty();

    /**
     * @param value sometimes null
     * @return true if the ValueRange contains that value
     */
    boolean contains(T value);

    /**
     * Select in random order, but without shuffling the elements.
     * Each element might be selected multiple times.
     * Scales well because it does not require caching.
     *
     * @param workingRandom never null, the {@link Random} to use when any random number is needed,
     *        so runs are reproducible.
     * @return never null
     */
    Iterator<T> createRandomIterator(Random workingRandom);

    // ************************************************************************
    // Default methods for CountableValueRange operations
    // ************************************************************************

    /**
     * Returns the number of elements in this value range.
     * <p>
     * This method is only supported by {@link CountableValueRange}.
     * For uncountable value ranges (such as continuous numeric ranges like {@code DoubleValueRange}),
     * this method throws {@link UnsupportedOperationException}.
     * <p>
     * In a {@link CountableValueRange}, this is consistent with {@link CountableValueRange#getSize()}.
     *
     * @return the exact number of elements, always {@code >= 0}
     * @throws UnsupportedOperationException if this value range is not countable
     * @see CountableValueRange#getSize()
     */
    default long getSize() {
        throw new UnsupportedOperationException(
                "This value range is uncountable. Use CountableValueRange for size operations.");
    }

    /**
     * Returns the element at the given index.
     * <p>
     * This method is only supported by {@link CountableValueRange}.
     * For uncountable value ranges (such as continuous numeric ranges),
     * this method throws {@link UnsupportedOperationException}.
     * <p>
     * In a {@link CountableValueRange}, this is consistent with {@link CountableValueRange#get(long)}.
     *
     * @param index always {@code <} {@link #getSize()}
     * @return sometimes null (if {@link PlanningVariable#nullable()} is true)
     * @throws UnsupportedOperationException if this value range is not countable
     * @see CountableValueRange#get(long)
     */
    default T get(long index) {
        throw new UnsupportedOperationException(
                "This value range is uncountable. Use CountableValueRange for indexed access.");
    }

    /**
     * Creates an iterator that returns elements in their original (natural) order.
     * <p>
     * This method is only supported by {@link CountableValueRange}.
     * For uncountable value ranges (such as continuous numeric ranges),
     * this method throws {@link UnsupportedOperationException}.
     * <p>
     * In a {@link CountableValueRange}, this is consistent with
     * {@link CountableValueRange#createOriginalIterator()}.
     *
     * @return never null
     * @throws UnsupportedOperationException if this value range is not countable
     * @see CountableValueRange#createOriginalIterator()
     */
    default Iterator<T> createOriginalIterator() {
        throw new UnsupportedOperationException(
                "This value range is uncountable. Use CountableValueRange for original iteration.");
    }

}
