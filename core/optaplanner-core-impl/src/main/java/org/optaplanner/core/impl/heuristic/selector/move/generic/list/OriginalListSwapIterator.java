package org.optaplanner.core.impl.heuristic.selector.move.generic.list;

import java.util.Collections;
import java.util.Iterator;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
import org.optaplanner.core.impl.heuristic.move.CompositeMove;
import org.optaplanner.core.impl.heuristic.move.Move;
import org.optaplanner.core.impl.heuristic.move.NoChangeMove;
import org.optaplanner.core.impl.heuristic.selector.common.iterator.UpcomingSelectionIterator;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;

/**
 *
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public class OriginalListSwapIterator<Solution_> extends UpcomingSelectionIterator<Move<Solution_>> {

    private final ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply;
    private final ListVariableDescriptor<Solution_> listVariableDescriptor;
    private final Iterator<Object> leftValueIterator;
    private final EntityIndependentValueSelector<Solution_> rightValueSelector;
    private Iterator<Object> rightValueIterator;

    private Object upcomingLeftValue;

    public OriginalListSwapIterator(
            ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply,
            EntityIndependentValueSelector<Solution_> leftValueSelector,
            EntityIndependentValueSelector<Solution_> rightValueSelector) {
        this.listVariableStateSupply = listVariableStateSupply;
        this.listVariableDescriptor = (ListVariableDescriptor<Solution_>) leftValueSelector.getVariableDescriptor();
        this.leftValueIterator = leftValueSelector.iterator();
        this.rightValueSelector = rightValueSelector;
        this.rightValueIterator = Collections.emptyIterator();
    }

    @Override
    protected Move<Solution_> createUpcomingSelection() {
        while (!rightValueIterator.hasNext()) {
            if (!leftValueIterator.hasNext()) {
                return noUpcomingSelection();
            }
            upcomingLeftValue = leftValueIterator.next();
            rightValueIterator = rightValueSelector.iterator();
        }

        Object upcomingRightValue = rightValueIterator.next();
        return buildSwapMove(listVariableStateSupply, listVariableDescriptor, upcomingLeftValue, upcomingRightValue);
    }

    static <Solution_> Move<Solution_> buildSwapMove(ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply,
            ListVariableDescriptor<Solution_> listVariableDescriptor, Object leftValue, Object rightValue) {
        ElementPosition leftPosition = listVariableStateSupply.getElementPosition(leftValue);
        ElementPosition rightPosition = listVariableStateSupply.getElementPosition(rightValue);
        boolean leftUnassigned = !(leftPosition instanceof ElementPosition.PositionInList);
        boolean rightUnassigned = !(rightPosition instanceof ElementPosition.PositionInList);
        if (leftUnassigned && rightUnassigned) {
            return new NoChangeMove<>();
        } else if (leftUnassigned) {
            ElementPosition.PositionInList rightDestination = rightPosition.ensureAssigned();
            return CompositeMove.buildMove(
                    new ListUnassignMove<>(listVariableDescriptor, rightDestination.entity(), rightDestination.index()),
                    new ListAssignMove<>(listVariableDescriptor, leftValue, rightDestination.entity(),
                            rightDestination.index()));
        } else if (rightUnassigned) {
            ElementPosition.PositionInList leftDestination = leftPosition.ensureAssigned();
            return CompositeMove.buildMove(
                    new ListUnassignMove<>(listVariableDescriptor, leftDestination.entity(), leftDestination.index()),
                    new ListAssignMove<>(listVariableDescriptor, rightValue, leftDestination.entity(),
                            leftDestination.index()));
        } else {
            ElementPosition.PositionInList leftDestination = leftPosition.ensureAssigned();
            ElementPosition.PositionInList rightDestination = rightPosition.ensureAssigned();
            return new ListSwapMove<>(
                    listVariableDescriptor,
                    leftDestination.entity(),
                    leftDestination.index(),
                    rightDestination.entity(),
                    rightDestination.index());
        }
    }
}
