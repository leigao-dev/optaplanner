package org.optaplanner.core.impl.heuristic.selector.list;

import java.util.Iterator;
import java.util.NoSuchElementException;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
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
    private final EntityIndependentValueSelector<Solution_> valueSelector;
    private final Iterator<Object> entityIterator;
    private final long totalSize;
    private final boolean allowsUnassignedValues;
    private final boolean maybeMovableValues;
    private final java.util.Random workingRandom;

    private Iterator<Object> valueIterator = null;

    ElementRefRandomIterator(
            ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply,
            EntitySelector<Solution_> entitySelector,
            EntityIndependentValueSelector<Solution_> valueSelector,
            java.util.Random workingRandom,
            long totalSize,
            boolean allowsUnassignedValues,
            boolean maybeMovableValues) {
        this.listVariableStateSupply = listVariableStateSupply;
        this.listVariableDescriptor = (ListVariableDescriptor<Solution_>) valueSelector.getVariableDescriptor();
        this.entitySelector = entitySelector;
        this.valueSelector = valueSelector;
        this.entityIterator = entitySelector.iterator();
        this.totalSize = totalSize;
        if (totalSize < 1) {
            throw new IllegalStateException("Impossible state: totalSize (" + totalSize + ") < 1");
        }
        this.allowsUnassignedValues = allowsUnassignedValues;
        this.maybeMovableValues = maybeMovableValues;
        this.workingRandom = workingRandom;
    }

    @Override
    public boolean hasNext() {
        return entityIterator.hasNext() || maybeMovableValues;
    }

    @Override
    public ElementRef next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        long entitySize = entitySelector.getSize();
        long entityBoundary = allowsUnassignedValues ? entitySize + 1 : entitySize;
        long random = RandomUtils.nextLong(workingRandom, allowsUnassignedValues ? totalSize + 1 : totalSize);

        if (allowsUnassignedValues && (random == 0 || !entityIterator.hasNext())) {
            return ElementRef.unassigned();
        } else if (random < entityBoundary) {
            Object entity = entityIterator.next();
            return ElementRef.of(entity, listVariableDescriptor.getFirstUnpinnedIndex(entity));
        } else {
            if (valueIterator == null) {
                valueIterator = valueSelector.iterator();
            }
            if (valueIterator.hasNext()) {
                Object value = valueIterator.next();
                ElementPosition position = listVariableStateSupply.getElementPosition(value);
                if (position instanceof ElementPosition.UnassignedElement) {
                    return ElementRef.unassigned();
                }
                ElementPosition.PositionInList positionInList = (ElementPosition.PositionInList) position;
                return ElementRef.of(positionInList.entity(), positionInList.index() + 1);
            } else {
                if (allowsUnassignedValues) {
                    return ElementRef.unassigned();
                }
                Object entity = entityIterator.next();
                int unpinnedSize = listVariableDescriptor.getUnpinnedSubListSize(entity);
                if (unpinnedSize == 0) {
                    return ElementRef.of(entity, listVariableDescriptor.getListSize(entity));
                }
                int randomIndex = workingRandom.nextInt(unpinnedSize + 1);
                return ElementRef.of(entity, listVariableDescriptor.getFirstUnpinnedIndex(entity) + randomIndex);
            }
        }
    }
}
