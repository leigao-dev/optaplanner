package org.optaplanner.core.impl.domain.valuerange;

import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRangeFactory;
import org.optaplanner.core.impl.domain.valuerange.sort.SortableValueRange;
import org.optaplanner.core.impl.domain.valuerange.sort.ValueRangeSorter;

/**
 * Abstract superclass for {@link CountableValueRange} (and therefore {@link ValueRange}).
 *
 * @see CountableValueRange
 * @see ValueRange
 * @see ValueRangeFactory
 */
public abstract class AbstractCountableValueRange<T> implements CountableValueRange<T>, SortableValueRange<T> {

    @Override
    public boolean isEmpty() {
        return getSize() == 0L;
    }

    @Override
    public ValueRange<T> sort(ValueRangeSorter<T> sorter) {
        // The sorting operation is not supported by default
        // and must be explicitly implemented by the child classes if needed.
        throw new UnsupportedOperationException();
    }

}
