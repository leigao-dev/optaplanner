package org.optaplanner.core.impl.heuristic.selector.list;

import java.util.Iterator;
import java.util.NoSuchElementException;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
import org.optaplanner.core.impl.heuristic.selector.common.iterator.UpcomingSelectionIterator;
import org.optaplanner.core.impl.heuristic.selector.entity.EntitySelector;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.solver.random.RandomUtils;

/**
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
final class ElementRefRandomIterator<Solution_> implements Iterator<ElementRef> {

    private final ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply;
    private final ListVariableDescriptor<Solution_> listVariableDescriptor;
    private final EntitySelector<Solution_> entitySelector;
    private final Iterator<Object> replayingValueIterator;
    private final EntityIndependentValueSelector<Solution_> valueSelector;
    private final Iterator<Object> entityIterator;
    private final long totalSize;
    private final boolean allowsUnassignedValues;
    private final boolean maybeMovableValues;
    private final java.util.Random workingRandom;

    private Iterator<Object> valueIterator = null;
    private Object selectedValue;
    private boolean hasNextValue = false;

    ElementRefRandomIterator(
            ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply,
            EntitySelector<Solution_> entitySelector,
            EntityIndependentValueSelector<Solution_> valueSelector,
            Iterator<Object> replayingValueIterator,
            java.util.Random workingRandom,
            long totalSize,
            boolean allowsUnassignedValues,
            boolean maybeMovableValues) {
        this.listVariableStateSupply = listVariableStateSupply;
        this.listVariableDescriptor = (ListVariableDescriptor<Solution_>) valueSelector.getVariableDescriptor();
        this.entitySelector = entitySelector;
        this.valueSelector = valueSelector;
        this.replayingValueIterator = replayingValueIterator;
        this.entityIterator = entitySelector.iterator();
        this.totalSize = totalSize;
        if (totalSize < 1) {
            throw new IllegalStateException("Impossible state: totalSize (" + totalSize + ") < 1");
        }
        this.allowsUnassignedValues = allowsUnassignedValues;
        this.maybeMovableValues = maybeMovableValues;
        this.workingRandom = workingRandom;
    }

    private void tryUpdateEntityIterator() {
        // We only update the entity iterator if the iterator is an instance of UpcomingSelectionIterator,
        // indicating that the entity from the previous move has already been recorded
        // and needs to be discarded.
        if (entityIterator instanceof UpcomingSelectionIterator<?> upcomingSelectionIterator) {
            // We discard the selection without invoking the next() operation in order to avoid skipping valid moves
            upcomingSelectionIterator.discardUpcomingSelection();
        }
    }

    private boolean hasNextValue() {
        if (hasNextValue) {
            return true;
        }
        if (replayingValueIterator == null) {
            return entityIterator.hasNext();
        }
        if (replayingValueIterator.hasNext()) {
            var oldValue = selectedValue;
            selectedValue = replayingValueIterator.next();
            if (oldValue != null && oldValue != selectedValue) {
                // It means the outer selector picked a new value
                // and the entity iterator must discard the previous entity
                tryUpdateEntityIterator();
            }
            // There will be a valid destination if the entity iterator has a next element
            // or if there is at least one non-pinned assigned value,
            // which would result in an unassigning move.
            return entityIterator.hasNext() || maybeMovableValues;
        }
        // There will be a valid destination if the entity iterator has a next element
        // or if there is at least one non-pinned assigned value,
        // which would result in an unassigning move.
        return selectedValue != null
                && (entityIterator.hasNext() || maybeMovableValues);
    }

    @Override
    public boolean hasNext() {
        // The valueSelector's hasNext() is insignificant.
        // The next random destination exists if and only if there is a next entity
        // and the replayed value is selected
        this.hasNextValue = hasNextValue();
        return hasNextValue;
    }

    @Override
    public ElementRef next() {
        if (!hasNextValue) {
            throw new NoSuchElementException();
        }
        this.hasNextValue = false;
        // This code operates under the assumption that the entity selector already filtered out all immovable entities.
        // At this point, entities are only partially pinned, or not pinned at all.
        long entitySize = entitySelector.getSize();
        // If we support unassigned values, we have to add 1 to all the sizes
        // to account for the unassigned destination, which is an extra element.
        long entityBoundary = allowsUnassignedValues ? entitySize + 1 : entitySize;
        long random = RandomUtils.nextLong(workingRandom, allowsUnassignedValues ? totalSize + 1 : totalSize);

        if (allowsUnassignedValues && (random == 0 || !entityIterator.hasNext())) {
            // We have already excluded all unassigned elements,
            // the only way to get an unassigned destination is to explicitly add it.
            return ElementRef.unassigned();
        } else if (random < entityBoundary) {
            // Start with the first unpinned value of each entity, or zero if no pinning.
            Object entity = entityIterator.next();
            return ElementRef.of(entity, listVariableDescriptor.getFirstUnpinnedIndex(entity));
        } else { // Value selector already returns only unpinned values.
            if (valueIterator == null) {
                valueIterator = valueSelector.iterator();
            }
            Object value = valueIterator.hasNext() ? valueIterator.next() : null;
            if (value == null) {
                // No more values are available; happens with pinning and/or unassigned.
                // This is effectively an off-by-N error where the filtering selectors report incorrect sizes
                // on account of not knowing how many values are going to be filtered out.
                // As a fallback, start picking random unpinned destinations until the iteration stops externally.
                // This skews the selection probability towards entities with fewer unpinned values,
                // but at this point, there is no other thing we could possibly do.
                Object entity = entityIterator.next();
                int unpinnedSize = listVariableDescriptor.getUnpinnedSubListSize(entity);
                if (unpinnedSize == 0) { // Only the last destination remains.
                    return ElementRef.of(entity, listVariableDescriptor.getListSize(entity));
                } else { // +1 to include the destination after the final element in the list.
                    int randomIndex = workingRandom.nextInt(unpinnedSize + 1);
                    return ElementRef.of(entity, listVariableDescriptor.getFirstUnpinnedIndex(entity) + randomIndex);
                }
            } else {
                ElementPosition position = listVariableStateSupply.getElementPosition(value);
                if (position instanceof ElementPosition.PositionInList positionInList) {
                    // +1 to include the destination after the final element in the list.
                    return ElementRef.of(positionInList.entity(), positionInList.index() + 1);
                }
                // Some selectors, like FilteringValueRangeSelector can still return unassigned values when bailing out
                return ElementRef.unassigned();
            }
        }
    }
}
