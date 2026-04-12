package org.optaplanner.core.impl.domain.valuerange.sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;

/**
 * Adapter that bridges {@link SelectionSorter} to {@link ValueRangeSorter}.
 */
public final class SelectionSorterAdapter<Solution_, T> implements ValueRangeSorter<T> {

    private final ScoreDirector<Solution_> scoreDirector;
    private final SelectionSorter<Solution_, T> innerSelectionSorter;

    public SelectionSorterAdapter(ScoreDirector<Solution_> scoreDirector,
            SelectionSorter<Solution_, T> innerSelectionSorter) {
        this.scoreDirector = scoreDirector;
        this.innerSelectionSorter = innerSelectionSorter;
    }

    public static <Solution_, T> ValueRangeSorter<T> of(ScoreDirector<Solution_> scoreDirector,
            SelectionSorter<Solution_, T> selectionSorter) {
        return new SelectionSorterAdapter<>(scoreDirector, selectionSorter);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void sort(List<T> selectionList) {
        innerSelectionSorter.sort(scoreDirector, selectionList);
    }

    @Override
    @SuppressWarnings("unchecked")
    public SortedSet<T> sort(Set<T> selectionSet) {
        SortedSet<T> sortedSet = new TreeSet<>();
        sortedSet.addAll(selectionSet);
        innerSelectionSorter.sort(scoreDirector, new ArrayList<>(sortedSet));
        return sortedSet;
    }

    public SelectionSorter<Solution_, T> getInnerSelectionSorter() {
        return innerSelectionSorter;
    }
}
