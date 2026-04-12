package org.optaplanner.core.impl.heuristic.selector.value.decorator;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Supplier;

import org.optaplanner.core.config.heuristic.selector.common.SelectionCacheType;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.heuristic.selector.AbstractDemandEnabledSelector;
import org.optaplanner.core.impl.heuristic.selector.common.ReachableValues;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.phase.scope.AbstractPhaseScope;
import org.optaplanner.core.impl.solver.scope.SolverScope;

/**
 * The decorator returns a list of reachable values for a specific value.
 * It enables the creation of a filtering tier when using entity-provided value ranges,
 * ensuring only valid and reachable values are returned.
 * A value is considered reachable to another value if both exist within their respective entity value ranges.
 *
 * @param <Solution_> the solution type
 */
public final class FilteringValueRangeSelector<Solution_> extends AbstractDemandEnabledSelector<Solution_>
        implements EntityIndependentValueSelector<Solution_> {

    private final EntityIndependentValueSelector<Solution_> nonReplayingValueSelector;
    private final EntityIndependentValueSelector<Solution_> replayingValueSelector;
    private final SelectionSorter<Solution_, Object> selectionSorter;
    private final boolean randomSelection;

    private Object replayedValue = null;
    private long valuesSize;
    private ReachableValues<Object, Object> reachableValues;

    private final boolean checkSourceAndDestination;

    public FilteringValueRangeSelector(EntityIndependentValueSelector<Solution_> nonReplayingValueSelector,
            EntityIndependentValueSelector<Solution_> replayingValueSelector, boolean randomSelection,
            boolean checkSourceAndDestination) {
        this.nonReplayingValueSelector = nonReplayingValueSelector;
        this.replayingValueSelector = replayingValueSelector;
        this.selectionSorter = null;
        this.randomSelection = randomSelection;
        this.checkSourceAndDestination = checkSourceAndDestination;
    }

    // ************************************************************************
    // Lifecycle methods
    // ************************************************************************

    @Override
    public void solvingStarted(SolverScope<Solution_> solverScope) {
        super.solvingStarted(solverScope);
        this.nonReplayingValueSelector.solvingStarted(solverScope);
        this.replayingValueSelector.solvingStarted(solverScope);
    }

    @Override
    public void solvingEnded(SolverScope<Solution_> solverScope) {
        super.solvingEnded(solverScope);
        this.nonReplayingValueSelector.solvingEnded(solverScope);
        this.replayingValueSelector.solvingEnded(solverScope);
    }

    @Override
    public void phaseStarted(AbstractPhaseScope<Solution_> phaseScope) {
        super.phaseStarted(phaseScope);
        this.nonReplayingValueSelector.phaseStarted(phaseScope);
        this.replayingValueSelector.phaseStarted(phaseScope);
        this.reachableValues = ReachableValues.of(
                (ListVariableDescriptor<Solution_>) nonReplayingValueSelector.getVariableDescriptor(),
                phaseScope.getScoreDirector(), null);
        this.valuesSize = reachableValues.getSize();
    }

    @Override
    public void phaseEnded(AbstractPhaseScope<Solution_> phaseScope) {
        super.phaseEnded(phaseScope);
        this.nonReplayingValueSelector.phaseEnded(phaseScope);
        this.replayingValueSelector.phaseEnded(phaseScope);
        this.reachableValues = null;
        this.replayedValue = null;
        this.valuesSize = 0;
    }

    // ************************************************************************
    // Worker methods
    // ************************************************************************

    public EntityIndependentValueSelector<Solution_> getNonReplayingValueSelector() {
        return nonReplayingValueSelector;
    }

    public EntityIndependentValueSelector<Solution_> getReplayingValueSelector() {
        return replayingValueSelector;
    }

    @Override
    public SelectionCacheType getCacheType() {
        return nonReplayingValueSelector.getCacheType();
    }

    @Override
    public org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor<Solution_> getVariableDescriptor() {
        return nonReplayingValueSelector.getVariableDescriptor();
    }

    @Override
    public boolean isCountable() {
        return true;
    }

    @Override
    public boolean isNeverEnding() {
        return randomSelection;
    }

    @Override
    public long getSize() {
        return valuesSize;
    }

    @Override
    public long getSize(Object entity) {
        return nonReplayingValueSelector.getSize(entity);
    }

    @Override
    public Iterator<Object> iterator(Object entity) {
        return nonReplayingValueSelector.iterator(entity);
    }

    @Override
    public Iterator<Object> endingIterator(Object entity) {
        return nonReplayingValueSelector.endingIterator(entity);
    }

    @Override
    public Iterator<Object> iterator() {
        if (randomSelection) {
            return new RandomFilteringValueRangeIterator<>(this::selectReplayedValue, reachableValues, workingRandom);
        } else {
            return new OriginalFilteringValueRangeIterator<>(this::selectReplayedValue, reachableValues);
        }
    }

    private Object selectReplayedValue() {
        Iterator<Object> iterator = replayingValueSelector.iterator();
        if (iterator.hasNext()) {
            replayedValue = iterator.next();
        }
        return replayedValue;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FilteringValueRangeSelector<?> that
                && Objects.equals(nonReplayingValueSelector, that.nonReplayingValueSelector)
                && Objects.equals(replayingValueSelector, that.replayingValueSelector);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nonReplayingValueSelector, replayingValueSelector);
    }

    private static class OriginalFilteringValueRangeIterator<Value_>
            extends org.optaplanner.core.impl.heuristic.selector.common.iterator.UpcomingSelectionIterator<Value_> {

        private final Supplier<Value_> upcomingValueSupplier;
        private final ReachableValues<?, Value_> reachableValues;
        private Iterator<Value_> valueIterator;

        private OriginalFilteringValueRangeIterator(Supplier<Value_> upcomingValueSupplier,
                ReachableValues<?, Value_> reachableValues) {
            this.reachableValues = Objects.requireNonNull(reachableValues);
            this.upcomingValueSupplier = Objects.requireNonNull(upcomingValueSupplier);
        }

        private void initialize() {
            if (valueIterator != null) {
                return;
            }
            Value_ currentUpcomingValue = upcomingValueSupplier.get();
            if (currentUpcomingValue == null) {
                valueIterator = Collections.emptyIterator();
            } else {
                List<Value_> allValues = reachableValues.extractValuesAsList(
                        Objects.requireNonNull(currentUpcomingValue));
                this.valueIterator = Objects.requireNonNull(allValues).iterator();
            }
        }

        @Override
        protected Value_ createUpcomingSelection() {
            initialize();
            if (!valueIterator.hasNext()) {
                return noUpcomingSelection();
            }
            return valueIterator.next();
        }
    }

    private static class RandomFilteringValueRangeIterator<Value_> implements Iterator<Value_> {

        private final Supplier<Value_> upcomingValueSupplier;
        private final ReachableValues<?, Value_> reachableValues;
        private final java.util.Random workingRandom;
        private Value_ currentUpcomingValue;
        private List<Value_> valueList;

        private RandomFilteringValueRangeIterator(Supplier<Value_> upcomingValueSupplier,
                ReachableValues<?, Value_> reachableValues, java.util.Random workingRandom) {
            this.upcomingValueSupplier = upcomingValueSupplier;
            this.reachableValues = Objects.requireNonNull(reachableValues);
            this.workingRandom = workingRandom;
        }

        private void checkReplayedValue() {
            Value_ oldUpcomingValue = currentUpcomingValue;
            currentUpcomingValue = upcomingValueSupplier.get();
            if (currentUpcomingValue == null) {
                valueList = Collections.emptyList();
            } else if (oldUpcomingValue != currentUpcomingValue) {
                loadValues();
            }
        }

        private void loadValues() {
            this.valueList = reachableValues.extractValuesAsList(currentUpcomingValue);
        }

        @Override
        public boolean hasNext() {
            checkReplayedValue();
            return valueList != null && !valueList.isEmpty();
        }

        @Override
        public Value_ next() {
            if (valueList.isEmpty()) {
                throw new NoSuchElementException();
            }
            int index = workingRandom.nextInt(valueList.size());
            return valueList.get(index);
        }
    }
}
