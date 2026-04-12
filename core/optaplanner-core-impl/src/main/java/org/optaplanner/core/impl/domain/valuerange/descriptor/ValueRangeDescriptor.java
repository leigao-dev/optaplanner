package org.optaplanner.core.impl.domain.valuerange.descriptor;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;

/**
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public interface ValueRangeDescriptor<Solution_> {

    /**
     * @return never null
     */
    GenuineVariableDescriptor<Solution_> getVariableDescriptor();

    /**
     * @return true if the {@link ValueRange} is countable
     *         (for example a double value range between 1.2 and 1.4 is not countable)
     */
    boolean isCountable();

    /**
     * If this method return true, this instance is safe to cast to {@link EntityIndependentValueRangeDescriptor},
     * otherwise it requires an entity to determine the {@link ValueRange}.
     *
     * @return true if the {@link ValueRange} is the same for all entities of the same solution
     */
    boolean isEntityIndependent();

    /**
     * @return true if the {@link ValueRange} might contain a planning entity instance
     *         (not necessarily of the same entity class as this entity class of this descriptor.
     */
    boolean mightContainEntity();

    /**
     * @param solution never null
     * @param entity never null. To avoid this parameter,
     *        use {@link EntityIndependentValueRangeDescriptor#extractValueRange} instead.
     * @return never null
     */
    ValueRange<?> extractValueRange(Solution_ solution, Object entity);

    /**
     * Extracts all values from all entities into a single composite value range.
     * This is used for entity-provided value ranges where each entity has its own set of possible values.
     * <p>
     * The default implementation throws {@link UnsupportedOperationException}.
     * Entity-independent descriptors should override this method.
     *
     * @param solution never null
     * @return never null, a {@link CountableValueRange} containing all values from all entities
     * @throws UnsupportedOperationException if this descriptor does not support entity-provided value ranges
     */
    default CountableValueRange<?> extractAllValues(Solution_ solution) {
        throw new UnsupportedOperationException(
                "extractAllValues is not supported by " + getClass().getSimpleName());
    }

    /**
     * Extracts the {@link ValueRange} from the planning entity.
     * If the value range is defined at the solution level instead,
     * this method reads the value range from there.
     *
     * @param solution never null
     * @param entity never null
     * @return never null
     */
    ValueRange<?> extractValuesFromEntity(Solution_ solution, Object entity);

    /**
     * Returns true if the value range can be extracted directly from the solution
     * without needing a specific entity instance.
     * <p>
     * This is used by {@code SolutionDescriptor.countUnassignedValues()} to determine
     * whether it can pass the solution as the entity parameter to {@link #extractValueRange}.
     * For solution-level value ranges (e.g., {@link FromSolutionPropertyValueRangeDescriptor}),
     * this returns true. For entity-level value ranges (e.g., {@link FromEntityPropertyValueRangeDescriptor}),
     * this returns false because a specific entity instance is required.
     *
     * @return true if the value range can be extracted from the solution directly
     */
    default boolean canExtractValueRangeFromSolution() {
        return isEntityIndependent();
    }

}
