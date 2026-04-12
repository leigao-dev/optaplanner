package org.optaplanner.core.impl.score.director;

import java.util.Objects;
import java.util.function.Consumer;

import org.optaplanner.core.impl.domain.solution.descriptor.SolutionDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.BasicVariableDescriptor;
import org.optaplanner.core.impl.util.MutableInt;
import org.optaplanner.core.impl.util.MutableLong;

/**
 * Computes and caches initialization statistics and problem size statistics
 * for a given solution using the {@link ValueRangeManager}.
 */
final class ValueRangeStatistics<Solution_> {

    private final ValueRangeManager<Solution_> valueRangeManager;
    private final SolutionDescriptor<Solution_> solutionDescriptor;
    private final Solution_ solution;
    private SolutionInitializationStatistics cachedInitializationStatistics = null;
    private ProblemSizeStatistics cachedProblemSizeStatistics = null;

    // Negative if not calculated, non-negative if cached
    private long cachedApproximateValueCount = -1L;
    private double cachedProblemScale = -1.0;

    ValueRangeStatistics(ValueRangeManager<Solution_> valueRangeManager, SolutionDescriptor<Solution_> solutionDescriptor,
            Solution_ solution) {
        this.valueRangeManager = valueRangeManager;
        this.solutionDescriptor = solutionDescriptor;
        this.solution = Objects.requireNonNull(solution,
                "Impossible state: initialization statistics requested before the working solution is known.");
    }

    Solution_ getSolution() {
        return solution;
    }

    @SuppressWarnings("unchecked")
    SolutionInitializationStatistics computeInitializationStatistics(Consumer<Object> finisher, boolean useCache) {
        if (useCache && cachedInitializationStatistics != null) {
            return cachedInitializationStatistics;
        }

        var uninitializedEntityCount = new MutableInt();
        var uninitializedVariableCount = new MutableInt();
        var unassignedValueCount = new MutableInt();
        var notInAnyListValueCount = new MutableInt();
        var genuineEntityCount = new MutableInt();
        var shadowEntityCount = new MutableInt();
        var approximateValueCount = new MutableLong();

        var listVariableDescriptor = solutionDescriptor.getListVariableDescriptor();
        if (listVariableDescriptor != null) {
            var countOnSolution =
                    (int) valueRangeManager.countOnSolution(listVariableDescriptor.getValueRangeDescriptor(), solution);
            notInAnyListValueCount.add(countOnSolution);
            if (!listVariableDescriptor.allowsUnassignedValues()) {
                unassignedValueCount.add(countOnSolution);
            }
        }

        for (var basicVariable : solutionDescriptor.getBasicVariableDescriptorList()) {
            if (basicVariable.getValueRangeDescriptor().isEntityIndependent()) {
                var countOnSolution = valueRangeManager.countOnSolution(basicVariable.getValueRangeDescriptor(), solution);
                approximateValueCount.add(countOnSolution);
            }
        }

        solutionDescriptor.visitAllEntities(solution, entity -> {
            var entityDescriptor = solutionDescriptor.findEntityDescriptorOrFail(entity.getClass());
            genuineEntityCount.increment();
            var uninitializedVariableCountForEntity = entityDescriptor.countUninitializedVariables(entity);
            if (uninitializedVariableCountForEntity > 0) {
                uninitializedEntityCount.increment();
                uninitializedVariableCount.add(uninitializedVariableCountForEntity);
            }
            if (finisher != null) {
                finisher.accept(entity);
            }

            for (var genuineVariable : entityDescriptor.getGenuineVariableDescriptorList()) {
                if (genuineVariable instanceof BasicVariableDescriptor<Solution_> basicVariableDescriptor
                        && !basicVariableDescriptor.getValueRangeDescriptor().isEntityIndependent()) {
                    approximateValueCount
                            .add(valueRangeManager.countOnEntity(basicVariableDescriptor.getValueRangeDescriptor(), entity));
                }
            }
            if (listVariableDescriptor == null || !entityDescriptor.hasAnyListVariables()) {
                return;
            }
            var countOnEntity = listVariableDescriptor.getListSize(entity);
            notInAnyListValueCount.subtract(countOnEntity);
            if (!listVariableDescriptor.allowsUnassignedValues()) {
                unassignedValueCount.subtract(countOnEntity);
            }
            if (!listVariableDescriptor.getValueRangeDescriptor().isEntityIndependent()) {
                approximateValueCount
                        .add(valueRangeManager.countOnEntity(listVariableDescriptor.getValueRangeDescriptor(), entity));
            }
        });

        var statistics = new SolutionInitializationStatistics(genuineEntityCount.intValue(),
                shadowEntityCount.intValue(),
                uninitializedEntityCount.intValue(), uninitializedVariableCount.intValue(), unassignedValueCount.intValue(),
                notInAnyListValueCount.intValue());
        if (cachedInitializationStatistics == null) {
            this.cachedInitializationStatistics = statistics;
        }
        cachedApproximateValueCount = approximateValueCount.longValue();
        cachedProblemScale = 0.0;
        return statistics;
    }

    public ProblemSizeStatistics getProblemSizeStatistics() {
        if (cachedProblemScale < 0) {
            computeInitializationStatistics(null, false);
        }
        if (cachedProblemSizeStatistics == null) {
            cachedProblemSizeStatistics = new ProblemSizeStatistics(
                    solutionDescriptor.getEntityCount(solution),
                    solutionDescriptor.getGenuineVariableCount(solution),
                    cachedApproximateValueCount,
                    cachedProblemScale);
        }
        return cachedProblemSizeStatistics;
    }

    long getApproximateValueCount() {
        if (cachedApproximateValueCount == -1) {
            computeInitializationStatistics(null, false);
        }
        return cachedApproximateValueCount;
    }

}
