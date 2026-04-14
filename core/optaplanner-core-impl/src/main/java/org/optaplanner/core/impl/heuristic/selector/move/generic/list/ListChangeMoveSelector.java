package org.optaplanner.core.impl.heuristic.selector.move.generic.list;

import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
import org.optaplanner.core.impl.domain.variable.supply.SupplyManager;
import org.optaplanner.core.impl.heuristic.move.Move;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionFilter;
import org.optaplanner.core.impl.heuristic.selector.list.DestinationSelector;
import org.optaplanner.core.impl.heuristic.selector.move.generic.GenericMoveSelector;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.heuristic.selector.value.ValueSelector;
import org.optaplanner.core.impl.heuristic.selector.value.decorator.FilteringValueSelector;
import org.optaplanner.core.impl.solver.scope.SolverScope;

public class ListChangeMoveSelector<Solution_> extends GenericMoveSelector<Solution_> {

    private final EntityIndependentValueSelector<Solution_> sourceValueSelector;
    private final DestinationSelector<Solution_> destinationSelector;
    private final boolean randomSelection;

    private ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply;

    private ValueSelector<Solution_> effectiveSourceValueSelector;

    public ListChangeMoveSelector(
            EntityIndependentValueSelector<Solution_> sourceValueSelector,
            DestinationSelector<Solution_> destinationSelector,
            boolean randomSelection) {
        this.sourceValueSelector = sourceValueSelector;
        this.destinationSelector = destinationSelector;
        this.randomSelection = randomSelection;

        phaseLifecycleSupport.addEventListener(sourceValueSelector);
        phaseLifecycleSupport.addEventListener(destinationSelector);
    }

    /**
     * Filters out pinned values from the value selector.
     * This is necessary because pinned values should not be moved.
     *
     * @param sourceValueSelector the value selector to filter
     * @param listVariableStateSupplier supplier for the list variable state
     * @return the filtered value selector, or the original if pinning is not supported
     */
    public static <Solution_> EntityIndependentValueSelector<Solution_> filterPinnedListPlanningVariableValuesWithIndex(
            EntityIndependentValueSelector<Solution_> sourceValueSelector,
            Supplier<ListVariableStateSupply<Solution_, Object, Object>> listVariableStateSupplier) {
        ListVariableDescriptor<Solution_> listVariableDescriptor =
                (ListVariableDescriptor<Solution_>) sourceValueSelector.getVariableDescriptor();
        boolean supportsPinning = listVariableDescriptor.supportsPinning();
        if (!supportsPinning) {
            // Don't incur the overhead of filtering values if there is no pinning support.
            return sourceValueSelector;
        }
        SelectionFilter<Solution_, Object> pinningFilter = (scoreDirector, selection) -> {
            ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply =
                    listVariableStateSupplier.get();
            ElementPosition elementPosition = listVariableStateSupply.getElementPosition(selection);
            if (elementPosition instanceof ElementPosition.UnassignedElement) {
                return true;
            }
            ElementPosition.PositionInList positionInList = (ElementPosition.PositionInList) elementPosition;
            Object entity = positionInList.entity();
            return !listVariableDescriptor.isElementPinned(scoreDirector, entity,
                    positionInList.index());
        };
        return (EntityIndependentValueSelector<Solution_>) FilteringValueSelector.create(sourceValueSelector,
                List.of(pinningFilter));
    }

    @Override
    public void solvingStarted(SolverScope<Solution_> solverScope) {
        super.solvingStarted(solverScope);
        ListVariableDescriptor<Solution_> listVariableDescriptor =
                (ListVariableDescriptor<Solution_>) sourceValueSelector.getVariableDescriptor();
        SupplyManager supplyManager = solverScope.getScoreDirector().getSupplyManager();
        listVariableStateSupply = supplyManager.demand(listVariableDescriptor.getStateDemand());

        if (listVariableDescriptor.supportsPinning()) {
            SelectionFilter<Solution_, Object> pinningFilter = (sd, value) -> {
                ElementPosition position = listVariableStateSupply.getElementPosition(value);
                if (position instanceof ElementPosition.UnassignedElement) {
                    return true;
                }
                ElementPosition.PositionInList pos = (ElementPosition.PositionInList) position;
                return !listVariableDescriptor.isElementPinned(sd, pos.entity(), pos.index());
            };
            effectiveSourceValueSelector = FilteringValueSelector.create(sourceValueSelector,
                    List.of(pinningFilter));
            phaseLifecycleSupport.addEventListener(effectiveSourceValueSelector);
        } else {
            effectiveSourceValueSelector = sourceValueSelector;
        }
    }

    @Override
    public Iterator<Move<Solution_>> iterator() {
        @SuppressWarnings("unchecked")
        EntityIndependentValueSelector<Solution_> effectiveSource =
                (EntityIndependentValueSelector<Solution_>) effectiveSourceValueSelector;
        if (randomSelection) {
            return new RandomListChangeIterator<>(
                    listVariableStateSupply,
                    effectiveSource,
                    destinationSelector);
        } else {
            return new OriginalListChangeIterator<>(
                    listVariableStateSupply,
                    effectiveSource,
                    destinationSelector);
        }
    }

    @Override
    public long getSize() {
        return sourceValueSelector.getSize() * destinationSelector.getSize();
    }

    @Override
    public boolean isCountable() {
        return sourceValueSelector.isCountable() && destinationSelector.isCountable();
    }

    @Override
    public boolean isNeverEnding() {
        return randomSelection || sourceValueSelector.isNeverEnding() || destinationSelector.isNeverEnding();
    }

    @Override
    public void solvingEnded(SolverScope<Solution_> solverScope) {
        super.solvingEnded(solverScope);
        listVariableStateSupply = null;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + sourceValueSelector + ", " + destinationSelector + ")";
    }
}
