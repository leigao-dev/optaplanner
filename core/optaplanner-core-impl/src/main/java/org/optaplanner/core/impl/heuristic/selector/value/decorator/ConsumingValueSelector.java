package org.optaplanner.core.impl.heuristic.selector.value.decorator;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Objects;
import java.util.Set;

import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;
import org.optaplanner.core.impl.heuristic.selector.AbstractDemandEnabledSelector;
import org.optaplanner.core.impl.heuristic.selector.common.iterator.UpcomingSelectionIterator;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.phase.scope.AbstractPhaseScope;

/**
 * Wraps a ValueSelector and tracks which values have been returned during this phase.
 * Once a value is consumed, it is permanently filtered out for the remainder of the phase,
 * preventing infinite loops when the underlying selector (e.g. UnassignedValueSelector)
 * would otherwise repeatedly yield the same unassigned value after a NoChangeMove.
 *
 * @param <Solution_> the solution type, the class with the PlanningSolution annotation
 */
public final class ConsumingValueSelector<Solution_>
        extends AbstractDemandEnabledSelector<Solution_>
        implements EntityIndependentValueSelector<Solution_> {

    private final EntityIndependentValueSelector<Solution_> childValueSelector;
    private final Set<Object> consumedValues = new HashSet<>();

    public ConsumingValueSelector(EntityIndependentValueSelector<Solution_> childValueSelector) {
        this.childValueSelector = childValueSelector;
        phaseLifecycleSupport.addEventListener(childValueSelector);
    }

    @Override
    public void phaseStarted(AbstractPhaseScope<Solution_> phaseScope) {
        super.phaseStarted(phaseScope);
        consumedValues.clear();
    }

    @Override
    public void phaseEnded(AbstractPhaseScope<Solution_> phaseScope) {
        super.phaseEnded(phaseScope);
        consumedValues.clear();
    }

    @Override
    public GenuineVariableDescriptor<Solution_> getVariableDescriptor() {
        return childValueSelector.getVariableDescriptor();
    }

    @Override
    public boolean isCountable() {
        return childValueSelector.isCountable();
    }

    @Override
    public boolean isNeverEnding() {
        return childValueSelector.isNeverEnding();
    }

    @Override
    public long getSize(Object entity) {
        return childValueSelector.getSize(entity);
    }

    @Override
    public long getSize() {
        return childValueSelector.getSize();
    }

    @Override
    public Iterator<Object> iterator(Object entity) {
        return iterator();
    }

    @Override
    public Iterator<Object> iterator() {
        return new ConsumingIterator(childValueSelector.iterator());
    }

    @Override
    public Iterator<Object> endingIterator(Object entity) {
        return new ConsumingIterator(childValueSelector.endingIterator(entity));
    }

    /**
     * Uses UpcomingSelectionIterator to dynamically skip values that have already been consumed.
     */
    private class ConsumingIterator extends UpcomingSelectionIterator<Object> {

        private final Iterator<Object> childIterator;

        ConsumingIterator(Iterator<Object> childIterator) {
            this.childIterator = childIterator;
        }

        @Override
        protected Object createUpcomingSelection() {
            while (childIterator.hasNext()) {
                Object value = childIterator.next();
                // add() returns false if the value was already in the set.
                // If it returns true, this is the first time we see it -> return it.
                // If false, skip and continue the loop to find the next unconsumed value.
                if (consumedValues.add(value)) {
                    return value;
                }
            }
            return noUpcomingSelection();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ConsumingValueSelector<?> that = (ConsumingValueSelector<?>) o;
        return Objects.equals(childValueSelector, that.childValueSelector);
    }

    @Override
    public int hashCode() {
        return Objects.hash(childValueSelector);
    }

    @Override
    public String toString() {
        return "Consuming(" + childValueSelector + ")";
    }
}
