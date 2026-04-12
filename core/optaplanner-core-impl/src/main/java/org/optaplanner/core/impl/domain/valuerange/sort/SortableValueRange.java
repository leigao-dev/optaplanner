package org.optaplanner.core.impl.domain.valuerange.sort;

import org.optaplanner.core.api.domain.valuerange.ValueRange;

/**
 * A value range that supports sorting operations.
 * <p>
 * The sorting operation copies the current value range and sorts it using the provided sorter.
 *
 * @param <T> the value type
 */
@FunctionalInterface
public interface SortableValueRange<T> {

    /**
     * The sorting operation copies the current value range and sorts it using the provided sorter.
     *
     * @param sorter never null, the value range sorter
     * @return A new instance of the value range, with the data sorted.
     */
    ValueRange<T> sort(ValueRangeSorter<T> sorter);

}
