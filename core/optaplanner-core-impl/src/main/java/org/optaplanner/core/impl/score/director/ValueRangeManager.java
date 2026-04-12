package org.optaplanner.core.impl.score.director;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;

import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.api.solver.change.ProblemChange;
import org.optaplanner.core.impl.domain.solution.descriptor.SolutionDescriptor;
import org.optaplanner.core.impl.domain.valuerange.descriptor.AbstractValueRangeDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;
import org.optaplanner.core.impl.heuristic.selector.common.ReachableValues;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;

/**
 * Caches value ranges for the current working solution,
 * allowing to quickly access these cached value ranges when needed.
 *
 * <p>
 * Outside a {@link ProblemChange}, value ranges are not allowed to change.
 * Call {@link #reset(Object)} every time the working solution changes through a problem fact,
 * so that all caches can be invalidated.
 *
 * <p>
 * Two score directors can never share the same instance of this class;
 * this class contains state that is specific to a particular instance of a working solution.
 * Even a clone of that same solution must not share the same instance of this class,
 * unless {@link #reset(Object)} is called with the clone;
 * failing to follow this rule will result in score corruptions as the cached value ranges reference
 * objects from the original working solution pre-clone.
 *
 * @param <Solution_> the solution type
 * @see ValueRange
 * @see ValueRangeProvider
 */
public final class ValueRangeManager<Solution_> {

    private final SolutionDescriptor<Solution_> solutionDescriptor;
    // Single value range descriptor requires no array
    private ValueRangeState<Solution_, ?, ?> singleValueRangeState;
    // Using multiple value range descriptors
    private final ValueRangeState<Solution_, ?, ?>[] multipleValueRangeState;
    private Solution_ cachedWorkingSolution = null;
    private ScoreDirector<Solution_> scoreDirector;
    private ValueRangeStatistics<Solution_> statistics;

    /**
     * Creates a new ValueRangeManager for the given solution.
     *
     * @param solutionDescriptor never null
     * @param solution never null
     * @return never null
     */
    public static <Solution_> ValueRangeManager<Solution_> of(SolutionDescriptor<Solution_> solutionDescriptor,
            Solution_ solution) {
        var valueRangeManager = new ValueRangeManager<>(solutionDescriptor);
        valueRangeManager.reset(solution);
        return valueRangeManager;
    }

    /**
     * It is not recommended for code other than {@link InnerScoreDirector} to create instances of this class.
     * See class-level documentation for more details.
     * For safety, prefer using {@link #of(SolutionDescriptor, Object)} to create an instance of this class
     * with a solution already set.
     *
     * @param solutionDescriptor never null
     */
    @SuppressWarnings("unchecked")
    public ValueRangeManager(SolutionDescriptor<Solution_> solutionDescriptor) {
        this.solutionDescriptor = Objects.requireNonNull(solutionDescriptor);
        var countDescriptor = solutionDescriptor.getValueRangeDescriptorCount();
        if (countDescriptor > 1) {
            this.multipleValueRangeState = new ValueRangeState[countDescriptor];
        } else {
            this.multipleValueRangeState = null;
        }
    }

    /**
     * Sets the ScoreDirector for sorting operations.
     * This must be called before any sorting is performed.
     *
     * @param scoreDirector never null
     */
    public void setScoreDirector(ScoreDirector<Solution_> scoreDirector) {
        this.scoreDirector = Objects.requireNonNull(scoreDirector);
    }

    private <Entity_, Value_> ValueRangeState<Solution_, Entity_, Value_>
            fromDescriptor(AbstractValueRangeDescriptor<Solution_> descriptor) {
        if (multipleValueRangeState == null) {
            // Null array means there are only one variable range descriptor
            if (singleValueRangeState == null) {
                singleValueRangeState = new ValueRangeState<>(descriptor,
                        Objects.requireNonNull(cachedWorkingSolution), scoreDirector);
            }
            return (ValueRangeState<Solution_, Entity_, Value_>) singleValueRangeState;
        } else {
            var descriptorState = multipleValueRangeState[descriptor.getOrdinal()];
            if (descriptorState == null) {
                descriptorState = new ValueRangeState<>(descriptor,
                        Objects.requireNonNull(cachedWorkingSolution), scoreDirector);
                multipleValueRangeState[descriptor.getOrdinal()] = descriptorState;
            }
            return (ValueRangeState<Solution_, Entity_, Value_>) descriptorState;
        }
    }

    /**
     * As defined by {@link #getFromSolution(AbstractValueRangeDescriptor, Object)},
     * but the solution is taken from the cached working solution.
     *
     * @param valueRangeDescriptor never null
     * @return never null
     * @throws IllegalStateException if called before {@link #reset(Object)} is called
     */
    public <Value_> ValueRange<Value_> getFromSolution(AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor) {
        if (cachedWorkingSolution == null) {
            throw new IllegalStateException("Impossible state: value range (%s) requested before the working solution is known."
                    .formatted(valueRangeDescriptor));
        }
        return getFromSolution(valueRangeDescriptor, cachedWorkingSolution);
    }

    /**
     * As defined by {@link #getFromSolution(AbstractValueRangeDescriptor, Object, SelectionSorter)},
     * but the solution is taken from the cached working solution.
     *
     * @param valueRangeDescriptor never null
     * @param sorter may be null, the sorter to apply
     * @return never null
     * @throws IllegalStateException if called before {@link #reset(Object)} is called
     */
    public <Value_> ValueRange<Value_> getFromSolution(AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor,
            SelectionSorter<Solution_, Value_> sorter) {
        if (cachedWorkingSolution == null) {
            throw new IllegalStateException("Impossible state: value range (%s) requested before the working solution is known."
                    .formatted(valueRangeDescriptor));
        }
        return getFromSolution(valueRangeDescriptor, cachedWorkingSolution, sorter);
    }

    /**
     * Gets the value range from the given solution.
     *
     * @param abstractValueRangeDescriptor never null
     * @param solution never null
     * @return never null
     */
    public <Value_> ValueRange<Value_> getFromSolution(AbstractValueRangeDescriptor<Solution_> abstractValueRangeDescriptor,
            Solution_ solution) {
        ValueRangeState<Solution_, ?, Value_> descriptor = fromDescriptor(abstractValueRangeDescriptor);
        return descriptor.getFromSolution(solution);
    }

    /**
     * Gets the value range from the given solution with optional sorting.
     *
     * @param abstractValueRangeDescriptor never null
     * @param solution never null
     * @param sorter may be null, the sorter to apply
     * @return never null
     */
    public <Value_> ValueRange<Value_> getFromSolution(AbstractValueRangeDescriptor<Solution_> abstractValueRangeDescriptor,
            Solution_ solution, SelectionSorter<Solution_, Value_> sorter) {
        ValueRangeState<Solution_, ?, Value_> descriptor = fromDescriptor(abstractValueRangeDescriptor);
        return descriptor.getFromSolution(solution, sorter);
    }

    /**
     * Gets the value range for the given entity.
     *
     * @param abstractValueRangeDescriptor never null
     * @param entity never null
     * @return never null
     * @throws IllegalStateException if called before {@link #reset(Object)} is called
     */
    public <Entity_, Value_> ValueRange<Value_>
            getFromEntity(AbstractValueRangeDescriptor<Solution_> abstractValueRangeDescriptor, Entity_ entity) {
        ValueRangeState<Solution_, Entity_, Value_> descriptor = fromDescriptor(abstractValueRangeDescriptor);
        return descriptor.getFromEntity(entity);
    }

    /**
     * Gets the value range for the given entity with optional sorting.
     *
     * @param abstractValueRangeDescriptor never null
     * @param entity never null
     * @param sorter may be null, the sorter to apply
     * @return never null
     * @throws IllegalStateException if called before {@link #reset(Object)} is called
     */
    public <Entity_, Value_> ValueRange<Value_> getFromEntity(
            AbstractValueRangeDescriptor<Solution_> abstractValueRangeDescriptor, Entity_ entity,
            SelectionSorter<Solution_, Value_> sorter) {
        ValueRangeState<Solution_, Entity_, Value_> descriptor = fromDescriptor(abstractValueRangeDescriptor);
        return descriptor.getFromEntity(entity, sorter);
    }

    /**
     * Counts the number of values in the value range for the given solution.
     *
     * @param abstractValueRangeDescriptor never null
     * @param solution never null
     * @return the number of values
     */
    public long countOnSolution(AbstractValueRangeDescriptor<Solution_> abstractValueRangeDescriptor, Solution_ solution) {
        return getFromSolution(abstractValueRangeDescriptor, solution).getSize();
    }

    /**
     * Counts the number of values in the value range for the given entity.
     *
     * @param abstractValueRangeDescriptor never null
     * @param entity never null
     * @return the number of values
     */
    public <Entity_> long countOnEntity(AbstractValueRangeDescriptor<Solution_> abstractValueRangeDescriptor, Entity_ entity) {
        return getFromEntity(abstractValueRangeDescriptor, entity).getSize();
    }

    /**
     * Gets the reachable values for the given variable descriptor.
     *
     * @param variableDescriptor never null
     * @return never null
     */
    public <Entity_, Value_> ReachableValues<Entity_, Value_>
            getReachableValues(GenuineVariableDescriptor<Solution_> variableDescriptor) {
        return getReachableValues(variableDescriptor, null);
    }

    /**
     * Gets the reachable values for the given variable descriptor with optional sorting.
     *
     * @param variableDescriptor never null
     * @param sorter may be null, the sorter to apply
     * @return never null
     */
    public <Entity_, Value_> ReachableValues<Entity_, Value_>
            getReachableValues(GenuineVariableDescriptor<Solution_> variableDescriptor,
                    SelectionSorter<Solution_, Value_> sorter) {
        ValueRangeState<Solution_, Entity_, Value_> descriptor = fromDescriptor(variableDescriptor.getValueRangeDescriptor());
        return descriptor.getReachableValues(variableDescriptor, sorter);
    }

    /**
     * Resets all caches and sets the new working solution.
     * <p>
     * This method must be called whenever the working solution changes,
     * such as after a problem fact change or when a new solution is set.
     *
     * @param workingSolution the new working solution, may be null to only reset caches
     */
    public void reset(Solution_ workingSolution) {
        singleValueRangeState = null;
        if (multipleValueRangeState != null) {
            Arrays.fill(multipleValueRangeState, null);
        }
        // We only update the cached solution if it is not null; null means to only reset the maps.
        if (workingSolution != null) {
            cachedWorkingSolution = workingSolution;
            statistics = null;
        }
    }

    // ************************************************************************
    // Statistics methods
    // ************************************************************************

    private ValueRangeStatistics<Solution_> ensureStatisticsInitialized(Solution_ solution) {
        if (statistics == null) {
            statistics = new ValueRangeStatistics<>(this, solutionDescriptor, Objects.requireNonNull(solution));
        } else if (statistics.getSolution() != solution) {
            return new ValueRangeStatistics<>(this, solutionDescriptor, Objects.requireNonNull(solution));
        }
        return statistics;
    }

    ValueRangeStatistics<Solution_> getStatistics() {
        return ensureStatisticsInitialized(Objects.requireNonNull(cachedWorkingSolution));
    }

    /**
     * Gets the initialization statistics for the current working solution.
     *
     * @return never null
     * @throws IllegalStateException if called before {@link #reset(Object)} is called
     */
    public SolutionInitializationStatistics getInitializationStatistics() {
        if (cachedWorkingSolution == null) {
            throw new IllegalStateException(
                    "Impossible state: initialization statistics requested before the working solution is known.");
        }
        return getInitializationStatistics(null);
    }

    /**
     * Gets the initialization statistics for the current working solution,
     * with an optional finisher callback.
     *
     * @param finisher may be null, a callback called for each entity during computation
     * @return never null
     */
    public SolutionInitializationStatistics getInitializationStatistics(Consumer<Object> finisher) {
        if (cachedWorkingSolution == null) {
            throw new IllegalStateException(
                    "Impossible state: initialization statistics requested before the working solution is known.");
        }
        return ensureStatisticsInitialized(cachedWorkingSolution).computeInitializationStatistics(finisher, true);
    }

    /**
     * Computes initialization statistics for a given solution (not necessarily the cached one).
     *
     * @param solution never null
     * @param finisher may be null
     * @return never null
     */
    public SolutionInitializationStatistics computeInitializationStatistics(Solution_ solution,
            Consumer<Object> finisher) {
        return ensureStatisticsInitialized(solution).computeInitializationStatistics(finisher, false);
    }

    /**
     * Gets the problem size statistics for the current working solution.
     *
     * @return never null
     */
    public ProblemSizeStatistics getProblemSizeStatistics() {
        return ensureStatisticsInitialized(Objects.requireNonNull(cachedWorkingSolution)).getProblemSizeStatistics();
    }

    /**
     * Returns the cached working solution.
     *
     * @return may be null if not yet set
     */
    public Solution_ getCachedWorkingSolution() {
        return cachedWorkingSolution;
    }

}
