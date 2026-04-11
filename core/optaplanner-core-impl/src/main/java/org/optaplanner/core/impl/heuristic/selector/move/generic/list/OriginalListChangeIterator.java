package org.optaplanner.core.impl.heuristic.selector.move.generic.list;

import java.util.Collections;
import java.util.Iterator;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
import org.optaplanner.core.impl.heuristic.move.Move;
import org.optaplanner.core.impl.heuristic.move.NoChangeMove;
import org.optaplanner.core.impl.heuristic.selector.common.iterator.UpcomingSelectionIterator;
import org.optaplanner.core.impl.heuristic.selector.list.DestinationSelector;
import org.optaplanner.core.impl.heuristic.selector.list.ElementRef;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;

/**
 *
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public class OriginalListChangeIterator<Solution_> extends UpcomingSelectionIterator<Move<Solution_>> {

    private final ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply;
    private final Iterator<Object> valueIterator;
    private final DestinationSelector<Solution_> destinationSelector;
    private Iterator<ElementRef> destinationIterator;

    private Object upcomingValue;

    public OriginalListChangeIterator(
            ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply,
            EntityIndependentValueSelector<Solution_> valueSelector,
            DestinationSelector<Solution_> destinationSelector) {
        this.listVariableStateSupply = listVariableStateSupply;
        this.valueIterator = valueSelector.iterator();
        this.destinationSelector = destinationSelector;
        this.destinationIterator = Collections.emptyIterator();
    }

    @Override
    protected Move<Solution_> createUpcomingSelection() {
        while (!destinationIterator.hasNext()) {
            if (!valueIterator.hasNext()) {
                return noUpcomingSelection();
            }
            upcomingValue = valueIterator.next();
            destinationIterator = destinationSelector.iterator();
        }

        ElementRef destination = destinationIterator.next();
        Move<Solution_> move = buildChangeMove(listVariableStateSupply, upcomingValue, destination);
        if (move == null) {
            return noUpcomingSelection();
        }
        return move;
    }

    static <Solution_> Move<Solution_> buildChangeMove(
            ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply,
            Object upcomingValue, ElementRef destination) {
        ListVariableDescriptor<Solution_> listVariableDescriptor = listVariableStateSupply.getListVariableDescriptor();
        ElementPosition sourcePosition = listVariableStateSupply.getElementPosition(upcomingValue);

        if (sourcePosition instanceof ElementPosition.PositionInList sourceElement) {
            if (destination.isUnassigned()) {
                return new ListUnassignMove<>(listVariableDescriptor, sourceElement.entity(), sourceElement.index());
            }
            return new ListChangeMove<>(
                    listVariableDescriptor,
                    sourceElement.entity(),
                    sourceElement.index(),
                    destination.getEntity(),
                    destination.getIndex());
        } else {
            if (destination.isUnassigned()) {
                return new NoChangeMove<>();
            }
            return new ListAssignMove<>(
                    listVariableDescriptor,
                    upcomingValue,
                    destination.getEntity(),
                    destination.getIndex());
        }
    }
}
