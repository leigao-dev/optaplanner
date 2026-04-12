package org.optaplanner.core.impl.domain.valuerange.sort;

import java.util.List;
import java.util.Set;
import java.util.SortedSet;

import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;

/**
 * Adapts a {@link SelectionSorter} to a {@link ValueRangeSorter}.
 * <p>
 * OptaPlanner's {@link SelectionSorter#sort(ScoreDirector, List)} requires a {@link ScoreDirector},
 * unlike Timefold's which takes a solution directly.
 * This adapter holds a reference to the ScoreDirector to bridge the gap.
 *
 * @param <Solution_> the solution type
 * @param <T> the value type
 */
public record SelectionSorterAdapter<Solution_, T>(ScoreDirector<Solution_> scoreDirector,
        SelectionSorter<Solution_, T> innerSelectionSorter)
        implements
            ValueRangeSorter<T> {

    public static <Solution_, T> ValueRangeSorter<T> of(ScoreDirector<Solution_> scoreDirector,
            SelectionSorter<Solution_, T> selectionSorter) {
        return new SelectionSorterAdapter<>(scoreDirector, selectionSorter);
    }

    @Override
    public void sort(List<T> selectionList) {
        innerSelectionSorter.sort(scoreDirector, selectionList);
    }

    @Override
    public SortedSet<T> sort(Set<T> selectionSet) {
        throw new UnsupportedOperationException(
                "OptaPlanner's SelectionSorter does not support sorting sets. Use the list-based sort instead.");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <S> SelectionSorter<S, T> getInnerSorter() {
        return (SelectionSorter<S, T>) innerSelectionSorter;
    }

}
