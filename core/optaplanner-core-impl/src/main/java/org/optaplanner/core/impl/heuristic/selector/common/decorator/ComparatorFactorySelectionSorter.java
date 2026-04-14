package org.optaplanner.core.impl.heuristic.selector.common.decorator;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.optaplanner.core.api.domain.common.ComparatorFactory;
import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.config.heuristic.selector.common.decorator.SelectionSorterOrder;

/**
 * Sorts a selection {@link List} based on a {@link ComparatorFactory}.
 * <p>
 * This sorter allows the comparator to be created dynamically based on the current solution,
 * which is useful when the sorting criteria depends on solution state.
 *
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 * @param <T> the selection type
 */
public final class ComparatorFactorySelectionSorter<Solution_, T> implements SelectionSorter<Solution_, T> {

    private final ComparatorFactory<Solution_, T> comparatorFactory;
    private final SelectionSorterOrder selectionSorterOrder;

    public ComparatorFactorySelectionSorter(ComparatorFactory<Solution_, T> comparatorFactory,
            SelectionSorterOrder selectionSorterOrder) {
        this.comparatorFactory = comparatorFactory;
        this.selectionSorterOrder = selectionSorterOrder;
    }

    @Override
    public void sort(ScoreDirector<Solution_> scoreDirector, List<T> selectionList) {
        Comparator<T> comparator = comparatorFactory.createComparator(scoreDirector.getWorkingSolution());
        switch (selectionSorterOrder) {
            case ASCENDING:
                selectionList.sort(comparator);
                break;
            case DESCENDING:
                selectionList.sort(Collections.reverseOrder(comparator));
                break;
            default:
                throw new IllegalStateException("The selectionSorterOrder (" + selectionSorterOrder
                        + ") is not implemented.");
        }
    }

}
