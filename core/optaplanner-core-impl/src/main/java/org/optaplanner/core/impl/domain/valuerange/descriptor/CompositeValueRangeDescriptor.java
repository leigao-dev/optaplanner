package org.optaplanner.core.impl.domain.valuerange.descriptor;

import java.util.ArrayList;
import java.util.List;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.impl.domain.valuerange.buildin.composite.CompositeCountableValueRange;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;

/**
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public class CompositeValueRangeDescriptor<Solution_> extends AbstractValueRangeDescriptor<Solution_>
        implements EntityIndependentValueRangeDescriptor<Solution_> {

    private final boolean canExtractValueRangeFromSolution;
    protected final List<AbstractValueRangeDescriptor<Solution_>> childValueRangeDescriptorList;

    public CompositeValueRangeDescriptor(
            int ordinal, GenuineVariableDescriptor<Solution_> variableDescriptor, boolean addNullInValueRange,
            List<AbstractValueRangeDescriptor<Solution_>> childValueRangeDescriptorList) {
        super(ordinal, variableDescriptor, addNullInValueRange);
        this.childValueRangeDescriptorList = childValueRangeDescriptorList;
        boolean canExtract = true;
        for (AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor : childValueRangeDescriptorList) {
            canExtract = canExtract && valueRangeDescriptor.canExtractValueRangeFromSolution();
        }
        this.canExtractValueRangeFromSolution = canExtract;
    }

    // ************************************************************************
    // Worker methods
    // ************************************************************************

    @Override
    public boolean isCountable() {
        return true;
    }

    @Override
    public boolean isEntityIndependent() {
        for (AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor : childValueRangeDescriptorList) {
            if (!valueRangeDescriptor.isEntityIndependent()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean canExtractValueRangeFromSolution() {
        return canExtractValueRangeFromSolution;
    }

    /**
     * Returns the number of value range descriptors in this composite, including the composite itself.
     * Used by {@code EntityDescriptor.getValueRangeCount()} for proper array sizing in {@code ValueRangeManager}.
     */
    public int getValueRangeCount() {
        return childValueRangeDescriptorList.size() + 1;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Override
    public CountableValueRange<?> extractAllValues(Solution_ solution) {
        List childValueRangeList = new ArrayList<>(childValueRangeDescriptorList.size());
        for (AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor : childValueRangeDescriptorList) {
            childValueRangeList.add(valueRangeDescriptor.extractAllValues(solution));
        }
        // Do not wrap with null here; null handling is done in ValueRangeState
        // to ensure only one null is added for the entire composite range
        return new CompositeCountableValueRange(childValueRangeList);
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Override
    public ValueRange<?> extractValuesFromEntity(Solution_ solution, Object entity) {
        List childValueRangeList = new ArrayList<>(childValueRangeDescriptorList.size());
        for (AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor : childValueRangeDescriptorList) {
            childValueRangeList.add(valueRangeDescriptor.extractValuesFromEntity(solution, entity));
        }
        // Do not wrap with null here; null handling is done in ValueRangeState
        // to ensure only one null is added for the entire composite range
        return new CompositeCountableValueRange(childValueRangeList);
    }

    @Override
    public ValueRange<?> extractValueRange(Solution_ solution, Object entity) {
        List<CountableValueRange<?>> childValueRangeList = new ArrayList<>(childValueRangeDescriptorList.size());
        for (AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor : childValueRangeDescriptorList) {
            childValueRangeList.add((CountableValueRange<?>) valueRangeDescriptor.extractValueRange(solution, entity));
        }
        // Do not wrap with null here; null handling is done in ValueRangeState
        return new CompositeCountableValueRange(childValueRangeList);
    }

    @Override
    public ValueRange<?> extractValueRange(Solution_ solution) {
        List<CountableValueRange<?>> childValueRangeList = new ArrayList<>(childValueRangeDescriptorList.size());
        for (AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor : childValueRangeDescriptorList) {
            EntityIndependentValueRangeDescriptor<Solution_> entityIndependentValueRangeDescriptor =
                    (EntityIndependentValueRangeDescriptor) valueRangeDescriptor;
            childValueRangeList.add((CountableValueRange) entityIndependentValueRangeDescriptor.extractValueRange(solution));
        }
        // Do not wrap with null here; null handling is done in ValueRangeState
        return new CompositeCountableValueRange(childValueRangeList);
    }

}
