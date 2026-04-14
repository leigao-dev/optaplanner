package org.optaplanner.core.api.domain.common;

import java.util.Comparator;

import org.optaplanner.core.api.domain.solution.PlanningSolution;

/**
 * Creates a {@link Comparator} to decide the order of a collection of planning values
 * for a {@link org.optaplanner.core.api.domain.variable.PlanningListVariable list variable}.
 * The planning values are then sorted by some specific metric, normally ascending.
 * <p>
 * This is particularly useful for construction heuristics and other algorithms
 * that benefit from processing planning values in a specific order.
 * <p>
 * Implementations are expected to be stateless.
 * The solver may choose to reuse instances.
 *
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 * @param <T> the planning value type
 *
 * @see org.optaplanner.core.api.domain.variable.PlanningListVariable#comparatorFactoryClass()
 */
@FunctionalInterface
public interface ComparatorFactory<Solution_, T> {

    /**
     * Creates a comparator for sorting planning values.
     *
     * @param solution never null, the {@link PlanningSolution} to which the planning values belong
     * @return never null, a comparator that sorts planning values in ascending order
     */
    Comparator<T> createComparator(Solution_ solution);

}
