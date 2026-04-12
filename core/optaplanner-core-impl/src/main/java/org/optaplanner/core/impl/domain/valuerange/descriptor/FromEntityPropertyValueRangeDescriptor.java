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

    public FromEntityPropertyValueRangeDescriptor(
            int ordinal, GenuineVariableDescriptor<Solution_> variableDescriptor, boolean addNullInValueRange,
            MemberAccessor memberAccessor) {
        super(ordinal, variableDescriptor, addNullInValueRange, memberAccessor);
    }

    /**
     * Returns whether null is included in the value range for unassigned values.
     */
    public boolean isAddNullInValueRange() {
        return addNullInValueRange;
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
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public CountableValueRange<?> extractAllValues(Solution_ solution) {
        EntityDescriptor<Solution_> entityDescriptor = getVariableDescriptor().getEntityDescriptor();
        List<?> entityList = entityDescriptor.extractEntities(solution);
        List<CountableValueRange> rangesFromEntities = new ArrayList<>(entityList.size());
        for (Object entity : entityList) {
            CountableValueRange valueRange = (CountableValueRange) extractValuesFromEntity(solution, entity);
            rangesFromEntities.add(valueRange);
        }
        return new CompositeCountableValueRange(rangesFromEntities);
    }

    @Override
    public ValueRange<?> extractValuesFromEntity(Solution_ solution, Object entity) {
        return readValueRange(entity, solution);
    }

    @Override
    public ValueRange<?> extractValueRange(Solution_ solution, Object entity) {
        return readValueRange(entity, solution);
    }

}
