package org.optaplanner.core.impl.domain.valuerange.descriptor;

import java.util.ArrayList;
import java.util.List;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.impl.domain.common.accessor.MemberAccessor;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.valuerange.buildin.composite.CompositeCountableValueRange;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;

/**
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public class FromEntityPropertyValueRangeDescriptor<Solution_>
        extends AbstractFromPropertyValueRangeDescriptor<Solution_> {

    public FromEntityPropertyValueRangeDescriptor(GenuineVariableDescriptor<Solution_> variableDescriptor,
            boolean addNullInValueRange, MemberAccessor memberAccessor) {
        super(variableDescriptor, addNullInValueRange, memberAccessor);
    }

    /**
     * Returns whether null is included in the value range for unassigned values.
     */
    public boolean isAddNullInValueRange() {
        return addNullInValueRange;
    }

    /**
     * Extracts all values from all entities into a single composite value range.
     * Used by {@code ReachableValues} to build the entity-value reachability index.
     */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Override
    public CountableValueRange<?> extractAllValues(Solution_ solution) {
        EntityDescriptor<Solution_> entityDescriptor = getVariableDescriptor().getEntityDescriptor();
        List<?> entityList = entityDescriptor.extractEntities(solution);
        List rangesFromEntities = new ArrayList<>(entityList.size());
        for (Object entity : entityList) {
            CountableValueRange valueRange = (CountableValueRange) extractValueRange(solution, entity);
            rangesFromEntities.add(valueRange);
        }
        return new CompositeCountableValueRange(rangesFromEntities);
    }

    // ************************************************************************
    // Worker methods
    // ************************************************************************

    @Override
    public boolean isEntityIndependent() {
        return false;
    }

    @Override
    public boolean canExtractValueRangeFromSolution() {
        return false;
    }

    @Override
    public ValueRange<?> extractValueRange(Solution_ solution, Object entity) {
        return readValueRange(entity);
    }

}
