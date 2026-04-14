package org.optaplanner.core.impl.domain.valuerange.sort;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;

import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.ComparatorFactorySelectionSorter;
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

    /**
     * Creates a ValueRangeSorter from a solution directly, without a ScoreDirector.
     * This is used when no ScoreDirector is available (e.g., in tests),
     * and the sorter does not actually need the ScoreDirector.
     * The sorter's sort method will be called with a null ScoreDirector.
     */
    public static <Solution_, T> ValueRangeSorter<T> of(Solution_ solution,
            SelectionSorter<Solution_, T> selectionSorter) {
        return new SolutionBasedAdapter<>(solution, selectionSorter);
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

    /**
     * A solution-based adapter that calls the sorter with a solution-wrapping ScoreDirector.
     * This works for sorters like ComparatorSelectionSorter (which ignores ScoreDirector)
     * and ComparatorFactorySelectionSorter (which needs ScoreDirector.getWorkingSolution()).
     */
    private static final class SolutionBasedAdapter<Solution_, T> implements ValueRangeSorter<T> {

        private final Solution_ solution;
        private final SelectionSorter<Solution_, T> innerSelectionSorter;

        SolutionBasedAdapter(Solution_ solution, SelectionSorter<Solution_, T> innerSelectionSorter) {
            this.solution = solution;
            this.innerSelectionSorter = innerSelectionSorter;
        }

        @Override
        @SuppressWarnings("unchecked")
        public void sort(List<T> selectionList) {
            if (innerSelectionSorter instanceof ComparatorFactorySelectionSorter) {
                // ComparatorFactorySelectionSorter needs ScoreDirector.getWorkingSolution()
                // Create a minimal proxy that only implements getWorkingSolution()
                var scoreDirector = (ScoreDirector<Solution_>) Proxy.newProxyInstance(
                        ScoreDirector.class.getClassLoader(),
                        new Class<?>[] { ScoreDirector.class },
                        (proxy, method, args) -> {
                            if (method.getName().equals("getWorkingSolution")) {
                                return solution;
                            }
                            if (method.getName().equals("toString")) {
                                return "SolutionScoreDirector[" + solution + "]";
                            }
                            if (method.getReturnType() == void.class) {
                                return null;
                            }
                            throw new UnsupportedOperationException(
                                    "Method " + method.getName() + " is not supported by SolutionScoreDirector");
                        });
                innerSelectionSorter.sort(scoreDirector, selectionList);
            } else {
                // Other sorters (like ComparatorSelectionSorter) don't use ScoreDirector
                innerSelectionSorter.sort(null, selectionList);
            }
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

}
