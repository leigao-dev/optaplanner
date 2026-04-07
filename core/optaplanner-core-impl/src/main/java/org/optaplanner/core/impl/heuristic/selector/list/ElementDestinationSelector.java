package org.optaplanner.core.impl.heuristic.selector.list;

import java.util.Collections;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
import org.optaplanner.core.impl.domain.variable.supply.SupplyManager;
import org.optaplanner.core.impl.heuristic.selector.AbstractSelector;
import org.optaplanner.core.impl.heuristic.selector.entity.EntitySelector;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.solver.random.RandomUtils;
import org.optaplanner.core.impl.solver.scope.SolverScope;

/**
 * Selects destinations for list variable change moves. The destination specifies a future position in a list variable,
 * expressed as an {@link ElementRef}, where a moved element or subList can be inserted.
 * <p>
 * Destination completeness is achieved by using both entity and value child selectors.
 * When an entity <em>A</em> is selected, the destination becomes <em>A[0]</em>.
 * When a value <em>x</em> is selected, its current position <em>A[i]</em> is determined using the list variable state supply
 * and
 * the destination becomes <em>A[i + 1]</em>.
 * <p>
 * Fairness in random selection is achieved by first deciding between entity and value selector with a probability that is
 * proportional to the entity/value ratio. The child entity and value selectors are assumed to be fair.
 *
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public class ElementDestinationSelector<Solution_> extends AbstractSelector<Solution_>
        implements DestinationSelector<Solution_> {

    private final EntitySelector<Solution_> entitySelector;
    private final EntityIndependentValueSelector<Solution_> valueSelector;
    private final boolean randomSelection;

    private ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply;

    public ElementDestinationSelector(
            EntitySelector<Solution_> entitySelector,
            EntityIndependentValueSelector<Solution_> valueSelector,
            boolean randomSelection) {
        this.entitySelector = entitySelector;
        this.valueSelector = valueSelector;
        this.randomSelection = randomSelection;

        phaseLifecycleSupport.addEventListener(entitySelector);
        phaseLifecycleSupport.addEventListener(valueSelector);
    }

    @Override
    public void solvingStarted(SolverScope<Solution_> solverScope) {
        super.solvingStarted(solverScope);
        SupplyManager supplyManager = solverScope.getScoreDirector().getSupplyManager();
        ListVariableDescriptor<Solution_> listVariableDescriptor =
                (ListVariableDescriptor<Solution_>) valueSelector.getVariableDescriptor();
        listVariableStateSupply = supplyManager.demand(listVariableDescriptor.getStateDemand());
    }

    @Override
    public void solvingEnded(SolverScope<Solution_> solverScope) {
        super.solvingEnded(solverScope);
        listVariableStateSupply = null;
    }

    @Override
    public long getSize() {
        if (entitySelector.getSize() == 0) {
            return 0;
        }
        ListVariableDescriptor<Solution_> listVariableDescriptor = getVariableDescriptor();
        if (listVariableDescriptor.allowsUnassignedValues()) {
            // Subtract unassigned elements from value selector size
            long valueSize = Math.max(0, valueSelector.getSize() - listVariableStateSupply.getUnassignedCount());
            return entitySelector.getSize() + valueSize;
        }
        return entitySelector.getSize() + valueSelector.getSize();
    }

    @Override
    public Iterator<ElementRef> iterator() {
        ListVariableDescriptor<Solution_> listVariableDescriptor = getVariableDescriptor();
        boolean allowsUnassignedValues = listVariableDescriptor.allowsUnassignedValues();

        if (randomSelection) {
            long entitySize = entitySelector.getSize();
            long valueSize = allowsUnassignedValues
                    ? Math.max(0, valueSelector.getSize() - listVariableStateSupply.getUnassignedCount())
                    : valueSelector.getSize();
            long totalSize = Math.addExact(entitySize, valueSize);

            Iterator<Object> entityIterator = entitySelector.iterator();
            Iterator<Object> valueIterator = valueSelector.iterator();

            return new Iterator<>() {
                @Override
                public boolean hasNext() {
                    // The valueSelector's hasNext() is insignificant. The next random destination exists if and only if
                    // there is a next entity.
                    return entityIterator.hasNext();
                }

                @Override
                public ElementRef next() {
                    if (RandomUtils.nextLong(workingRandom, totalSize) < entitySize) {
                        Object entity = entityIterator.next();
                        int destinationIndex = listVariableDescriptor.getFirstUnpinnedIndex(entity);
                        return ElementRef.of(entity, destinationIndex);
                    }
                    // Value selection path
                    if (!valueIterator.hasNext()) {
                        // No more values available (can happen with pinning filtering).
                        // Fallback to selecting a random entity destination.
                        if (!entityIterator.hasNext()) {
                            throw new NoSuchElementException();
                        }
                        Object entity = entityIterator.next();
                        int unpinnedSize = listVariableDescriptor.getUnpinnedSubListSize(entity);
                        if (unpinnedSize == 0) {
                            // Only the last destination remains.
                            return ElementRef.of(entity, listVariableDescriptor.getListSize(entity));
                        } else {
                            int randomIndex = workingRandom.nextInt(unpinnedSize + 1);
                            return ElementRef.of(entity, listVariableDescriptor.getFirstUnpinnedIndex(entity) + randomIndex);
                        }
                    }
                    Object value = valueIterator.next();
                    ElementPosition pos = listVariableStateSupply.getElementPosition(value);
                    if (pos instanceof ElementPosition.UnassignedElement) {
                        // Skip unassigned values - fallback to entity selection
                        if (!entityIterator.hasNext()) {
                            throw new NoSuchElementException();
                        }
                        Object entity = entityIterator.next();
                        int destinationIndex = listVariableDescriptor.getFirstUnpinnedIndex(entity);
                        return ElementRef.of(entity, destinationIndex);
                    }
                    ElementPosition.PositionInList positionInList = (ElementPosition.PositionInList) pos;
                    return ElementRef.of(positionInList.entity(), positionInList.index() + 1);
                }
            };
        } else {
            if (entitySelector.getSize() == 0) {
                return Collections.emptyIterator();
            }
            // Start with the first unpinned value of each entity, or zero if no pinning
            Stream<ElementRef> entityStream = StreamSupport.stream(entitySelector.spliterator(), false)
                    .map(entity -> {
                        int destinationIndex = listVariableDescriptor.getFirstUnpinnedIndex(entity);
                        return ElementRef.of(entity, destinationIndex);
                    });
            // Value selector guarantees only unpinned values
            Stream<ElementRef> valueStream = StreamSupport.stream(valueSelector.spliterator(), false)
                    .map(value -> {
                        ElementPosition pos = listVariableStateSupply.getElementPosition(value);
                        if (pos instanceof ElementPosition.UnassignedElement) {
                            // Skip unassigned values
                            return null;
                        }
                        ElementPosition.PositionInList positionInList = (ElementPosition.PositionInList) pos;
                        return ElementRef.of(positionInList.entity(), positionInList.index() + 1);
                    })
                    .filter(Objects::nonNull);

            if (allowsUnassignedValues) {
                // Add unassigned option at the end
                return Stream.concat(
                        Stream.concat(entityStream, valueStream),
                        Stream.of(ElementRef.unassigned()))
                        .iterator();
            } else {
                return Stream.concat(entityStream, valueStream).iterator();
            }
        }
    }

    @Override
    public boolean isCountable() {
        return entitySelector.isCountable() && valueSelector.isCountable();
    }

    @Override
    public boolean isNeverEnding() {
        return randomSelection || entitySelector.isNeverEnding() || valueSelector.isNeverEnding();
    }

    public ListVariableDescriptor<Solution_> getVariableDescriptor() {
        return (ListVariableDescriptor<Solution_>) valueSelector.getVariableDescriptor();
    }

    public EntityDescriptor<Solution_> getEntityDescriptor() {
        return entitySelector.getEntityDescriptor();
    }

    public Iterator<Object> endingIterator() {
        return Stream.concat(
                StreamSupport.stream(Spliterators.spliterator(entitySelector.endingIterator(),
                        entitySelector.getSize(), 0), false),
                StreamSupport.stream(Spliterators.spliterator(valueSelector.endingIterator(null),
                        valueSelector.getSize(), 0), false))
                .iterator();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ElementDestinationSelector<?> that = (ElementDestinationSelector<?>) o;
        return randomSelection == that.randomSelection
                && Objects.equals(entitySelector, that.entitySelector)
                && Objects.equals(valueSelector, that.valueSelector);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entitySelector, valueSelector, randomSelection);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + entitySelector + ", " + valueSelector + ")";
    }
}
