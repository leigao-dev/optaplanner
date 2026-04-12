package org.optaplanner.core.impl.domain.valuerange.sort;

import java.util.List;
import java.util.Set;
import java.util.SortedSet;

import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;

/**
 * Adapts a {@link SelectionSorter} to a {@link ValueRangeSorter}.
 *
 * @param <Solution_> the solution type
 * @param <T> the value type
 */
public record SelectionSorterAdapter<Solution_, T>(SelectionSorter<Solution_, T> innerSelectionSorter)
        implements
            ValueRangeSorter<T> {

    public static <Solution_, T> ValueRangeSorter<T> of(SelectionSorter<Solution_, T> selectionSorter) {
        return new SelectionSorterAdapter<>(selectionSorter);
    }

    @Override
    public void sort(List<T> selectionList) {
        // Note: This simplified version does not use ScoreDirector
        // Full implementation would need access to ScoreDirector
        throw new UnsupportedOperationException(
                "Sorting requires ScoreDirector. Use the full ValueRangeManager sorting API instead.");
    }

    @Override
    public SortedSet<T> sort(Set<T> selectionSet) {
        // Note: This simplified version does not use ScoreDirector
        throw new UnsupportedOperationException(
                "Sorting requires ScoreDirector. Use the full ValueRangeManager sorting API instead.");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <S> SelectionSorter<S, T> getInnerSorter() {
        return (SelectionSorter<S, T>) innerSelectionSorter;
    }

}
