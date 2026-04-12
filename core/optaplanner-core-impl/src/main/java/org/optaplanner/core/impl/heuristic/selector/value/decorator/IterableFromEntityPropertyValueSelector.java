package org.optaplanner.core.impl.heuristic.selector.value.decorator;

import java.util.Iterator;

import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.config.heuristic.selector.common.SelectionCacheType;
import org.optaplanner.core.impl.domain.valuerange.descriptor.ValueRangeDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;
import org.optaplanner.core.impl.heuristic.selector.AbstractDemandEnabledSelector;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.heuristic.selector.value.FromEntityPropertyValueSelector;
import org.optaplanner.core.impl.phase.scope.AbstractPhaseScope;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;
import org.optaplanner.core.impl.solver.scope.SolverScope;

/**
 * The value range for list variables requires the selector to be entity-independent,
 * as it needs to fetch the entire list of values.
 * Fetching the list of values is not a problem when the value range is located within the solution class,
 * serving as a single source of truth.
 * In cases where it is entity-dependent,
 * the list of entities must be read to generate the corresponding list of values.
 * <p>
 * This selector adapts {@link FromEntityPropertyValueSelector} to behave like an entity-independent selector
 * and meets the requirement to retrieve the complete list of values.
 *
 * @param <Solution_> the solution type
 */
public final class IterableFromEntityPropertyValueSelector<Solution_>
        extends AbstractDemandEnabledSelector<Solution_> implements EntityIndependentValueSelector<Solution_> {

    private final FromEntityPropertyValueSelector<Solution_> childValueSelector;
    private final SelectionCacheType minimumCacheType;
    private final boolean randomSelection;
    private final ValueRangeDescriptor<Solution_> valueRangeDescriptor;
    private InnerScoreDirector<Solution_, ?> innerScoreDirector = null;

    public IterableFromEntityPropertyValueSelector(FromEntityPropertyValueSelector<Solution_> childValueSelector,
            boolean randomSelection) {
        this(childValueSelector, SelectionCacheType.JUST_IN_TIME, randomSelection);
    }

    public IterableFromEntityPropertyValueSelector(FromEntityPropertyValueSelector<Solution_> childValueSelector,
            SelectionCacheType minimumCacheType, boolean randomSelection) {
        this.childValueSelector = childValueSelector;
        this.minimumCacheType = minimumCacheType;
        this.randomSelection = randomSelection;
        this.valueRangeDescriptor = childValueSelector.getVariableDescriptor().getValueRangeDescriptor();
    }

    // ************************************************************************
    // Life-cycle methods
    // ************************************************************************

    @Override
    public void solvingStarted(SolverScope<Solution_> solverScope) {
        super.solvingStarted(solverScope);
        this.childValueSelector.solvingStarted(solverScope);
    }

    @Override
    public void solvingEnded(SolverScope<Solution_> solverScope) {
        super.solvingEnded(solverScope);
        childValueSelector.solvingEnded(solverScope);
    }

    @Override
    public void phaseStarted(AbstractPhaseScope<Solution_> phaseScope) {
        super.phaseStarted(phaseScope);
        childValueSelector.phaseStarted(phaseScope);
        this.innerScoreDirector = phaseScope.getScoreDirector();
    }

    @Override
    public void phaseEnded(AbstractPhaseScope<Solution_> phaseScope) {
        super.phaseEnded(phaseScope);
        childValueSelector.phaseEnded(phaseScope);
        this.innerScoreDirector = null;
    }

    // ************************************************************************
    // Worker methods
    // ************************************************************************

    public FromEntityPropertyValueSelector<Solution_> getChildValueSelector() {
        return childValueSelector;
    }

    public SelectionSorter<Solution_, Object> getSelectionSorter() {
        return null;
    }

    @Override
    public SelectionCacheType getCacheType() {
        return minimumCacheType;
    }

    @Override
    public GenuineVariableDescriptor<Solution_> getVariableDescriptor() {
        return childValueSelector.getVariableDescriptor();
    }

    @Override
    public long getSize(Object entity) {
        return childValueSelector.getSize(entity);
    }

    @Override
    public Iterator<Object> iterator(Object entity) {
        return childValueSelector.iterator(entity);
    }

    @Override
    public Iterator<Object> endingIterator(Object entity) {
        return childValueSelector.endingIterator(entity);
    }

    @Override
    public boolean isNeverEnding() {
        return randomSelection;
    }

    @Override
    public boolean isCountable() {
        return true;
    }

    @Override
    public long getSize() {
        return innerScoreDirector.getValueRangeManager()
                .getFromSolution(
                        (org.optaplanner.core.impl.domain.valuerange.descriptor.AbstractValueRangeDescriptor<Solution_>) valueRangeDescriptor)
                .getSize();
    }

    @Override
    public Iterator<Object> iterator() {
        @SuppressWarnings("unchecked")
        ValueRange<Object> valueRange = (ValueRange<Object>) innerScoreDirector.getValueRangeManager()
                .getFromSolution(
                        (org.optaplanner.core.impl.domain.valuerange.descriptor.AbstractValueRangeDescriptor<Solution_>) valueRangeDescriptor);
        if (randomSelection) {
            return valueRange.createRandomIterator(workingRandom);
        } else {
            return valueRange.createOriginalIterator();
        }
    }

    @Override
    public boolean equals(Object other) {
        return childValueSelector.equals(other);
    }

    @Override
    public int hashCode() {
        return childValueSelector.hashCode();
    }
}
