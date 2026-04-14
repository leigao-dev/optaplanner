package org.optaplanner.core.impl.heuristic.selector.value.decorator;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Supplier;

import org.optaplanner.core.config.heuristic.selector.common.SelectionCacheType;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
import org.optaplanner.core.impl.domain.variable.supply.SupplyManager;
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
    private ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply;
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
        ListVariableDescriptor<Solution_> listVariableDescriptor =
                (ListVariableDescriptor<Solution_>) nonReplayingValueSelector.getVariableDescriptor();
        SupplyManager supplyManager = phaseScope.getSolverScope().getScoreDirector().getSupplyManager();
        this.listVariableStateSupply = supplyManager.demand(listVariableDescriptor.getStateDemand());
        this.nonReplayingValueSelector.phaseStarted(phaseScope);
        this.replayingValueSelector.phaseStarted(phaseScope);
        this.reachableValues = phaseScope.getScoreDirector().getValueRangeManager()
                .getReachableValues(listVariableDescriptor, selectionSorter);
        this.valuesSize = reachableValues.getSize();
    }

    @Override
    public void phaseEnded(AbstractPhaseScope<Solution_> phaseScope) {
        super.phaseEnded(phaseScope);
        this.nonReplayingValueSelector.phaseEnded(phaseScope);
        this.replayingValueSelector.phaseEnded(phaseScope);
        this.replayedValue = null;
        this.reachableValues = null;
        this.listVariableStateSupply = null;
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
        return new OriginalFilteringValueRangeIterator<>(this::selectReplayedValue, reachableValues,
                listVariableStateSupply, checkSourceAndDestination);
    }

    /**
     * The expected replayed value corresponds to the selected value when the replaying selector has the next value.
     * Once it is selected, it will be reused until a new value is replayed by the recorder selector.
     */
    private Object selectReplayedValue() {
        Iterator<Object> iterator = replayingValueSelector.iterator();
        if (iterator.hasNext()) {
            replayedValue = iterator.next();
        }
        return replayedValue;
    }

    @Override
    public Iterator<Object> iterator() {
        if (randomSelection) {
            return new RandomFilteringValueRangeIterator<>(this::selectReplayedValue, reachableValues,
                    listVariableStateSupply, workingRandom, checkSourceAndDestination);
        } else {
            return new OriginalFilteringValueRangeIterator<>(this::selectReplayedValue, reachableValues,
                    listVariableStateSupply, checkSourceAndDestination);
        }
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

    // ************************************************************************
    // Inner classes - Iterator implementations with reachability filtering
    // ************************************************************************

    private abstract class AbstractFilteringValueRangeIterator<Entity_, Value_> implements Iterator<Value_> {
        private final Supplier<Value_> upcomingValueSupplier;
        private final ListVariableStateSupply<Solution_, Entity_, Value_> listVariableStateSupply;
        private final ReachableValues<Entity_, Value_> reachableValues;
        private final boolean checkSourceAndDestination;
        private boolean initialized = false;
        private boolean hasData = false;
        private Value_ currentUpcomingValue;
        private Entity_ currentUpcomingEntity;
        private List<Value_> currentUpcomingValueList;

        AbstractFilteringValueRangeIterator(Supplier<Value_> upcomingValueSupplier,
                ReachableValues<Entity_, Value_> reachableValues,
                ListVariableStateSupply<Solution_, Entity_, Value_> listVariableStateSupply,
                boolean checkSourceAndDestination) {
            this.upcomingValueSupplier = upcomingValueSupplier;
            this.reachableValues = Objects.requireNonNull(reachableValues);
            this.listVariableStateSupply = listVariableStateSupply;
            this.checkSourceAndDestination = checkSourceAndDestination;
        }

        void initialize() {
            if (initialized) {
                return;
            }
            checkUpcomingValue();
        }

        void checkUpcomingValue() {
            if (currentUpcomingValue != null) {
                var updatedUpcomingValue = upcomingValueSupplier.get();
                if (updatedUpcomingValue != currentUpcomingValue) {
                    // The iterator may be reused
                    // like in the ElementRefRandomIterator,
                    // even if the entity has changed.
                    // Therefore,
                    // we need to update the value list to ensure it is consistent.
                    loadValues(updatedUpcomingValue);
                }
            } else {
                loadValues(upcomingValueSupplier.get());
            }
        }

        /**
         * This method initializes the basic structure required for the child iterators,
         * including the upcoming entity and the upcoming list.
         *
         * @param upcomingValue the upcoming value
         */
        @SuppressWarnings("unchecked")
        private void loadValues(Value_ upcomingValue) {
            if (upcomingValue == null) {
                noData();
                return;
            }
            if (upcomingValue == currentUpcomingValue) {
                return;
            }
            currentUpcomingValue = upcomingValue;
            currentUpcomingEntity = null;
            currentUpcomingValueList = null;
            if (checkSourceAndDestination) {
                // Load the current assigned entity of the selected value
                var position = listVariableStateSupply.getElementPosition(currentUpcomingValue);
                if (position instanceof ElementPosition.PositionInList positionInList) {
                    currentUpcomingEntity = (Entity_) positionInList.entity();
                }
            }
            currentUpcomingValueList = reachableValues.extractValuesAsList(currentUpcomingValue);
            processUpcomingValue(currentUpcomingValue, currentUpcomingValueList);
            this.hasData = !currentUpcomingValueList.isEmpty();
            this.initialized = true;
        }

        abstract void processUpcomingValue(Value_ upcomingValue, List<Value_> upcomingList);

        boolean hasNoData() {
            return !hasData;
        }

        private void noData() {
            this.currentUpcomingEntity = null;
            this.hasData = false;
            this.initialized = true;
            this.currentUpcomingValueList = Collections.emptyList();
        }

        @SuppressWarnings("unchecked")
        boolean isReachable(Value_ destinationValue) {
            Entity_ destinationEntity = null;
            var assignedDestinationPosition = listVariableStateSupply.getElementPosition(destinationValue);
            if (assignedDestinationPosition instanceof ElementPosition.PositionInList elementPosition) {
                destinationEntity = (Entity_) elementPosition.entity();
            }
            if (checkSourceAndDestination) {
                return reachableValues.isEntityReachable(Objects.requireNonNull(currentUpcomingValue), destinationEntity)
                        && reachableValues.isEntityReachable(Objects.requireNonNull(destinationValue), currentUpcomingEntity);
            } else {
                return reachableValues.isEntityReachable(Objects.requireNonNull(currentUpcomingValue), destinationEntity);
            }
        }
    }

    private class OriginalFilteringValueRangeIterator<Entity_, Value_>
            extends AbstractFilteringValueRangeIterator<Entity_, Value_> {
        // The value iterator returns all reachable values
        private Iterator<Value_> reachableValueIterator;
        private Value_ selected = null;

        private OriginalFilteringValueRangeIterator(Supplier<Value_> upcomingValueSupplier,
                ReachableValues<Entity_, Value_> reachableValues,
                ListVariableStateSupply<Solution_, Entity_, Value_> listVariableStateSupply,
                boolean checkSourceAndDestination) {
            super(upcomingValueSupplier, reachableValues, listVariableStateSupply, checkSourceAndDestination);
        }

        @Override
        void processUpcomingValue(Value_ upcomingValue, List<Value_> upcomingList) {
            reachableValueIterator = Objects.requireNonNull(upcomingList).iterator();
            this.selected = null;
        }

        @Override
        public boolean hasNext() {
            this.selected = pickNext();
            return selected != null;
        }

        private Value_ pickNext() {
            if (selected != null) {
                throw new IllegalStateException("The next value has already been picked.");
            }
            initialize();
            this.selected = null;
            while (reachableValueIterator.hasNext()) {
                var value = reachableValueIterator.next();
                if (isReachable(value)) {
                    return value;
                }
            }
            return null;
        }

        @Override
        public Value_ next() {
            if (selected == null) {
                throw new NoSuchElementException();
            }
            var result = selected;
            this.selected = null;
            return result;
        }
    }

    private class RandomFilteringValueRangeIterator<Entity_, Value_>
            extends AbstractFilteringValueRangeIterator<Entity_, Value_> {

        private final java.util.Random workingRandom;
        private int maxBailoutSize;
        private Value_ replayedValue;
        private List<Value_> reachableValueList = null;

        private RandomFilteringValueRangeIterator(Supplier<Value_> upcomingValueSupplier,
                ReachableValues<Entity_, Value_> reachableValues,
                ListVariableStateSupply<Solution_, Entity_, Value_> listVariableStateSupply, java.util.Random workingRandom,
                boolean checkSourceAndDestination) {
            super(upcomingValueSupplier, reachableValues, listVariableStateSupply, checkSourceAndDestination);
            this.workingRandom = workingRandom;
        }

        @Override
        void processUpcomingValue(Value_ upcomingValue, List<Value_> upcomingList) {
            this.replayedValue = upcomingValue;
            this.reachableValueList = Objects.requireNonNull(upcomingList);
            this.maxBailoutSize = reachableValueList.size();
        }

        @Override
        public boolean hasNext() {
            checkUpcomingValue();
            return reachableValues != null && reachableValueList != null && !reachableValueList.isEmpty();
        }

        @Override
        public Value_ next() {
            if (hasNoData()) {
                throw new NoSuchElementException();
            }
            var bailoutSize = maxBailoutSize;
            do {
                bailoutSize--;
                var index = workingRandom.nextInt(reachableValueList.size());
                var next = reachableValueList.get(index);
                if (isReachable(next)) {
                    return next;
                }
            } while (bailoutSize > 0);
            // if a valid move is not found with the given bailout size,
            // we assign the same value to the left side, which will result in a non-doable move
            return replayedValue;
        }
    }
}
