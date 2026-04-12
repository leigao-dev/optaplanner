package org.optaplanner.core.impl.domain.valuerange.sort;

import java.util.List;
import java.util.Set;
import java.util.SortedSet;

/**
 * Basic contract for sorting a range of elements.
 *
 * @param <T> the value range type
 */
public interface ValueRangeSorter<T> {

    /**
     * Performs an in-place sorting operation on the given selection list.
     *
     * @param selectionList never null, a {@link List} of values that will be sorted.
     */
    void sort(List<T> selectionList);

    /**
     * Creates a copy of the provided set and sorts the data.
     *
     * @param selectionSet never null, a {@link Set} of values that will be used as input for sorting.
     * @return never null, a sorted {@link SortedSet}
     */
    SortedSet<T> sort(Set<T> selectionSet);

}
