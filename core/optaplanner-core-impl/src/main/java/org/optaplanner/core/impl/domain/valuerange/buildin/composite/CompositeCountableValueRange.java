package org.optaplanner.core.impl.domain.valuerange.buildin.composite;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.impl.domain.valuerange.AbstractCountableValueRange;
import org.optaplanner.core.impl.domain.valuerange.ValueRangeCache;
import org.optaplanner.core.impl.domain.valuerange.sort.ValueRangeSorter;

/**
 * A composite value range that combines multiple child value ranges.
 * Automatically deduplicates values to ensure semantic alignment with Timefold.
 *
 * <p>
 * This implementation uses {@link ValueRangeCache} to provide:
 * <ul>
 * <li>Automatic deduplication of values across child value ranges</li>
 * <li>Fast random access via index</li>
 * <li>Fast lookup via contains()</li>
 * </ul>
 *
 * @param <T> the value type
 */
public class CompositeCountableValueRange<T> extends AbstractCountableValueRange<T> {

    private final List<? extends CountableValueRange<T>> childValueRangeList;
    private final ValueRangeCache<T> cache;

    /**
     * Creates a new composite value range from the given child value ranges.
     * Values are automatically deduplicated.
     *
     * @param childValueRangeList never null
     */
    public CompositeCountableValueRange(List<? extends CountableValueRange<T>> childValueRangeList) {
        this.childValueRangeList = childValueRangeList;

        // Calculate the maximum child value range size for initial cache capacity
        long maximumSize = 0L;
        for (CountableValueRange<T> childValueRange : childValueRangeList) {
            long size = childValueRange.getSize();
            if (size > maximumSize) {
                maximumSize = size;
            }
        }

        // Create cache and populate with deduplicated values
        this.cache = ValueRangeCache.of((int) maximumSize);
        for (CountableValueRange<T> childValueRange : childValueRangeList) {
            // If the child value range includes nulls, we will ignore them.
            // They will be added later by the wrapper (NullableCountableValueRange), if necessary.
            if (childValueRange instanceof NullableCountableValueRange<T> nullableCountableValueRange) {
                childValueRange = (CountableValueRange<T>) nullableCountableValueRange.getChildValueRange();
            }
            Iterator<T> iterator = childValueRange.createOriginalIterator();
            while (iterator.hasNext()) {
                cache.add(iterator.next());
            }
        }
    }

    /**
     * Private constructor for creating a composite value range with an existing cache.
     * Used internally for maintaining the cache across operations.
     */
    private CompositeCountableValueRange(List<? extends CountableValueRange<T>> childValueRangeList,
            ValueRangeCache<T> cache) {
        this.childValueRangeList = childValueRangeList;
        this.cache = cache;
    }

    /**
     * Returns the list of child value ranges.
     *
     * @return never null
     */
    public List<? extends ValueRange<T>> getChildValueRangeList() {
        return childValueRangeList;
    }

    @Override
    public long getSize() {
        return cache.getSize();
    }

    @Override
    public T get(long index) {
        return cache.get((int) index);
    }

    @Override
    public boolean contains(T value) {
        return cache.contains(value);
    }

    @Override
    public ValueRange<T> sort(ValueRangeSorter<T> sorter) {
        // Collect all values into a list, sort them, and return a new ListValueRange
        var sortableList = new ArrayList<T>();
        Iterator<T> iterator = cache.iterator();
        while (iterator.hasNext()) {
            sortableList.add(iterator.next());
        }
        sorter.sort(sortableList);
        return new org.optaplanner.core.impl.domain.valuerange.buildin.collection.ListValueRange<>(sortableList);
    }

    @Override
    public Iterator<T> createOriginalIterator() {
        return cache.iterator();
    }

    @Override
    public Iterator<T> createRandomIterator(Random workingRandom) {
        return cache.iterator(workingRandom);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CompositeCountableValueRange<?> that)) {
            return false;
        }
        return childValueRangeList.equals(that.childValueRangeList);
    }

    @Override
    public int hashCode() {
        return childValueRangeList.hashCode();
    }

    @Override
    public String toString() {
        return "CompositeCountableValueRange(" + cache + ")";
    }

}
