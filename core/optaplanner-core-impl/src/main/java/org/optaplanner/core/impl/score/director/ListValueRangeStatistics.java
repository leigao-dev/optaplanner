
package org.optaplanner.core.impl.score.director;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.util.MathUtils;

/**
 * Computes the problem scale contribution from list variables.
 * Ported from Timefold's ListValueRangeStatistics.
 */
public final class ListValueRangeStatistics<Solution_> {

    private final ListVariableDescriptor<Solution_> listVariableDescriptor;
    private final ValueRangeManager<Solution_> valueRangeManager;

    public ListValueRangeStatistics(ListVariableDescriptor<Solution_> listVariableDescriptor,
            ValueRangeManager<Solution_> valueRangeManager) {
        this.listVariableDescriptor = listVariableDescriptor;
        this.valueRangeManager = valueRangeManager;
    }

    public long computeListProblemScaleLog(long logBase) {
        if (listVariableDescriptor == null) {
            // No list variable
            return 0L;
        }
        var allowsUnassignedValues = listVariableDescriptor.allowsUnassignedValues();
        var reachableValues = valueRangeManager.getReachableValues(listVariableDescriptor);
        var entityCount = reachableValues.extractAllEntitiesAsSet().size();
        if (entityCount == 0) {
            // No entities
            return 0L;
        }
        if (allowsUnassignedValues) {
            // Unassigned values are treated as if they are assigned to a virtual entity to simplify calculations
            entityCount++;
        }

        var valueSet = reachableValues.extractAllValuesAsSet();
        var valueCount = valueSet.size();
        var validPercentageLog = 0L;
        var additionalCount = allowsUnassignedValues ? 1 : 0;

        for (var value : valueSet) {
            validPercentageLog += MathUtils.getScaledApproximateLog(MathUtils.LOG_PRECISION, logBase,
                    ((double) reachableValues.getReachableEntitiesSize(value) + additionalCount) / entityCount);
        }

        return MathUtils.getPossibleArrangementsScaledApproximateLog(MathUtils.LOG_PRECISION, logBase,
                valueCount, entityCount) + validPercentageLog;
    }
}
