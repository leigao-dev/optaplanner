package org.optaplanner.core.impl.domain.solution.descriptor;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.score.director.ListValueRangeStatistics;
import org.optaplanner.core.impl.score.director.ValueRangeManager;
import org.optaplanner.core.impl.util.MathUtils;

/**
 * Tracks the problem scale for both basic and list variables.
 * Ported from Timefold's ProblemScaleTracker.
 */
public class ProblemScaleTracker<Solution_> {
    private final long logBase;
    private final ListValueRangeStatistics<Solution_> listValueRangeStatistics;
    private long basicProblemScaleLog = 0L;
    private long cachedTotalProblemScaleLog = -1L;

    public ProblemScaleTracker(ListVariableDescriptor<Solution_> listVariableDescriptor,
            ValueRangeManager<Solution_> valueRangeManager,
            long logBase) {
        this.logBase = logBase;
        this.listValueRangeStatistics = new ListValueRangeStatistics<>(listVariableDescriptor, valueRangeManager);
    }

    public long getProblemScaleLog() {
        if (cachedTotalProblemScaleLog != -1L) {
            return cachedTotalProblemScaleLog;
        }
        cachedTotalProblemScaleLog = basicProblemScaleLog + listValueRangeStatistics.computeListProblemScaleLog(logBase);
        return cachedTotalProblemScaleLog;
    }

    public void addBasicProblemScale(long count) {
        if (count == 0) {
            // Log(0) = -infinity; also an invalid problem (since there are no
            // valid values for the variable, including null)
            return;
        }
        basicProblemScaleLog += MathUtils.getScaledApproximateLog(MathUtils.LOG_PRECISION, logBase, count);
    }
}
