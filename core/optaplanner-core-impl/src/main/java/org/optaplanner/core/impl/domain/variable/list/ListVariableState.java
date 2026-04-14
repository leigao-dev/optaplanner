package org.optaplanner.core.impl.domain.variable.list;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.valuerange.descriptor.EntityIndependentValueRangeDescriptor;
import org.optaplanner.core.impl.domain.valuerange.descriptor.ValueRangeDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * Internal state tracker for list variable element positions.
 * <p>
 * Uses {@link MutablePosition} to avoid creating new {@link ElementPosition.PositionInList}
 * objects on the hot path. The position is only materialized when requested.
 *
 * @param <Solution_> the solution type
 */
final class ListVariableState<Solution_> {

    private final ListVariableDescriptor<Solution_> sourceVariableDescriptor;

    private ExternalizedIndexVariableProcessor<Solution_> externalizedIndexProcessor = null;
    private ExternalizedInverseVariableProcessor<Solution_> externalizedInverseProcessor = null;

    private boolean requiresPositionMap = true;
    private int unassignedCount = 0;
    private Map<Object, MutablePosition> elementPositionMap;

    public ListVariableState(ListVariableDescriptor<Solution_> sourceVariableDescriptor) {
        this.sourceVariableDescriptor = sourceVariableDescriptor;
    }

    public void linkShadowVariable(ExternalizedIndexVariableProcessor<Solution_> processor) {
        this.externalizedIndexProcessor = processor;
        updateRequiresPositionMap();
    }

    public void linkShadowVariable(ExternalizedInverseVariableProcessor<Solution_> processor) {
        this.externalizedInverseProcessor = processor;
        updateRequiresPositionMap();
    }

    private void updateRequiresPositionMap() {
        boolean newRequiresPositionMap = externalizedIndexProcessor == null || externalizedInverseProcessor == null;
        if (requiresPositionMap && !newRequiresPositionMap) {
            // Both are now externalized, no need for position map
            elementPositionMap = null;
        } else if (!requiresPositionMap && newRequiresPositionMap) {
            // One was removed, need position map again
            elementPositionMap = new IdentityHashMap<>();
        }
        requiresPositionMap = newRequiresPositionMap;
    }

    public boolean hasIndexProcessor() {
        return externalizedIndexProcessor != null;
    }

    public boolean hasInverseProcessor() {
        return externalizedInverseProcessor != null;
    }

    /**
     * Initialize the state from the working solution.
     */
    public void initialize(InnerScoreDirector<Solution_, ?> scoreDirector) {
        ListVariableDescriptor<Solution_> variableDescriptor = sourceVariableDescriptor;
        Solution_ workingSolution = scoreDirector.getWorkingSolution();
        ValueRangeDescriptor<Solution_> valueRangeDescriptor = variableDescriptor.getValueRangeDescriptor();

        long totalElements;
        if (valueRangeDescriptor.canExtractValueRangeFromSolution()) {
            EntityIndependentValueRangeDescriptor<Solution_> entityIndependentDescriptor =
                    (EntityIndependentValueRangeDescriptor<Solution_>) valueRangeDescriptor;
            CountableValueRange<?> countableValueRange = (CountableValueRange<?>) entityIndependentDescriptor
                    .extractValueRange(workingSolution);
            totalElements = countableValueRange.getSize();
        } else {
            totalElements = aggregateValueRangeSizeFromEntities(workingSolution, valueRangeDescriptor);
        }

        int assignedElements = 0;
        EntityDescriptor<Solution_> entityDescriptor = variableDescriptor.getEntityDescriptor();
        for (Object entity : entityDescriptor.extractEntities(workingSolution)) {
            assignedElements += variableDescriptor.getListSize(entity);
        }

        unassignedCount = (int) totalElements - assignedElements;

        // Recalculate requiresPositionMap based on current processor state
        updateRequiresPositionMap();
        // Ensure elementPositionMap is created/cleared if required (matches Timefold behavior)
        if (requiresPositionMap) {
            if (elementPositionMap == null) {
                elementPositionMap = new IdentityHashMap<>();
            } else {
                elementPositionMap.clear();
            }
        }

        entityDescriptor.visitAllEntities(workingSolution, entity -> {
            List<Object> assignedElementsList = variableDescriptor.getListVariable(entity);
            int index = 0;
            for (Object element : assignedElementsList) {
                addElementInternal(entity, element, index, scoreDirector);
                index++;
            }
        });
    }

    /**
     * Internal add method for initialization (does not decrement unassignedCount,
     * since it's already calculated correctly before iteration).
     */
    private void addElementInternal(Object entity, Object element, int index,
            InnerScoreDirector<Solution_, ?> scoreDirector) {
        if (requiresPositionMap && elementPositionMap != null) {
            var oldPosition = elementPositionMap.put(element, new MutablePosition(entity, index));
            if (oldPosition != null) {
                throw new IllegalStateException(
                        "The supply for list variable (%s) is corrupted, because the element (%s) at index (%d) already exists (%s)."
                                .formatted(sourceVariableDescriptor, element, index, oldPosition));
            }
        }
        if (externalizedIndexProcessor != null) {
            externalizedIndexProcessor.addElement(scoreDirector, element, index);
        }
        if (externalizedInverseProcessor != null) {
            externalizedInverseProcessor.addElement(scoreDirector, entity, element);
        }
    }

    /**
     * Add an element to the tracked state.
     */
    public void addElement(Object entity, List<Object> elements, Object element, int index,
            InnerScoreDirector<Solution_, ?> scoreDirector) {
        boolean wasUnassigned;
        if (requiresPositionMap) {
            if (elementPositionMap == null) {
                // Map not initialized, initialize it lazily
                elementPositionMap = new IdentityHashMap<>();
            }
            var oldPosition = elementPositionMap.put(element, new MutablePosition(entity, index));
            if (oldPosition != null) {
                throw new IllegalStateException(
                        "The supply for list variable (%s) is corrupted, because the element (%s) at index (%d) already exists (%s)."
                                .formatted(sourceVariableDescriptor, element, index, oldPosition));
            }
            // Element was unassigned (not in map = not assigned to any entity)
            wasUnassigned = true;
        } else {
            Object oldInverse = externalizedInverseProcessor.getInverseSingleton(element);
            wasUnassigned = oldInverse == null;
        }
        if (externalizedIndexProcessor != null) {
            externalizedIndexProcessor.addElement(scoreDirector, element, index);
        }
        if (externalizedInverseProcessor != null) {
            externalizedInverseProcessor.addElement(scoreDirector, entity, element);
        }
        if (wasUnassigned) {
            unassignedCount--;
        }
    }

    /**
     * Unassign an element from the tracked state.
     * <p>
     * If the element is not tracked (was never assigned), this method returns early
     * since the element is already considered unassigned.
     */
    public void unassignElement(Object element, InnerScoreDirector<Solution_, ?> scoreDirector) {
        boolean wasTracked;
        if (requiresPositionMap) {
            if (elementPositionMap == null) {
                // Map not initialized, element was never tracked.
                return;
            }
            wasTracked = elementPositionMap.remove(element) != null;
        } else {
            wasTracked = externalizedInverseProcessor.getInverseSingleton(element) != null;
        }

        // If element was never tracked, it was already unassigned. Nothing to do.
        if (!wasTracked) {
            return;
        }

        if (externalizedIndexProcessor != null) {
            externalizedIndexProcessor.unassignElement(scoreDirector, element);
        }
        if (externalizedInverseProcessor != null) {
            externalizedInverseProcessor.unassignElement(scoreDirector, element);
        }
        unassignedCount++;
    }

    /**
     * Remove all elements belonging to an entity (used when entity is removed).
     * Increments unassignedCount by the number of elements removed.
     */
    public void removeEntity(Object entity, List<Object> elements,
            InnerScoreDirector<Solution_, ?> scoreDirector) {
        unassignedCount += elements.size();
        for (Object element : elements) {
            if (requiresPositionMap && elementPositionMap != null) {
                elementPositionMap.remove(element);
            }
            if (externalizedIndexProcessor != null) {
                externalizedIndexProcessor.unassignElement(scoreDirector, element);
            }
            if (externalizedInverseProcessor != null) {
                externalizedInverseProcessor.unassignElement(scoreDirector, element);
            }
        }
    }

    /**
     * Update an element's position. Returns true if the position actually changed.
     * This is the key method for the early termination optimization.
     */
    public boolean changeElement(Object entity, List<Object> elements, int index,
            InnerScoreDirector<Solution_, ?> scoreDirector) {
        Object element = elements.get(index);
        boolean positionChanged = processElementPosition(entity, element, index);
        if (positionChanged) {
            if (externalizedIndexProcessor != null) {
                externalizedIndexProcessor.addElement(scoreDirector, element, index);
            }
            if (externalizedInverseProcessor != null) {
                externalizedInverseProcessor.addElement(scoreDirector, entity, element);
            }
        }
        return positionChanged;
    }

    private boolean processElementPosition(Object entity, Object element, int index) {
        if (requiresPositionMap) {
            if (elementPositionMap == null) {
                // Map not initialized (e.g., test without working solution).
                // Can't track positions, so return true to be safe.
                return true;
            }
            MutablePosition oldPosition = elementPositionMap.get(element);
            if (oldPosition == null) {
                elementPositionMap.put(element, new MutablePosition(entity, index));
                unassignedCount--;
                return true;
            }
            boolean entityChanged = entity != oldPosition.getEntity();
            boolean indexChanged = index != oldPosition.getIndex();
            if (entityChanged || indexChanged) {
                oldPosition.setEntity(entity);
                oldPosition.setIndex(index);
            }
            return entityChanged || indexChanged;
        } else {
            Object oldEntity = getInverseSingleton(element);
            if (oldEntity == null) {
                unassignedCount--;
                return true;
            }
            Integer oldIndex = getIndex(element);
            if (oldIndex == null) {
                return true;
            }
            boolean entityChanged = entity != oldEntity;
            boolean indexChanged = index != oldIndex;
            return entityChanged || indexChanged;
        }
    }

    public ElementPosition getElementPosition(Object planningValue) {
        if (requiresPositionMap) {
            if (elementPositionMap == null) {
                return ElementPosition.unassigned();
            }
            MutablePosition mutablePosition = elementPositionMap.get(planningValue);
            if (mutablePosition == null) {
                return ElementPosition.unassigned();
            }
            return mutablePosition.getPosition();
        } else {
            Object inverse = externalizedInverseProcessor.getInverseSingleton(planningValue);
            if (inverse == null) {
                return ElementPosition.unassigned();
            }
            return ElementPosition.of(inverse, externalizedIndexProcessor.getIndex(planningValue));
        }
    }

    public Integer getIndex(Object planningValue) {
        if (externalizedIndexProcessor == null) {
            if (elementPositionMap == null) {
                return null;
            }
            MutablePosition position = elementPositionMap.get(planningValue);
            if (position == null) {
                return null;
            }
            return position.getIndex();
        }
        return externalizedIndexProcessor.getIndex(planningValue);
    }

    public Object getInverseSingleton(Object planningValue) {
        if (externalizedInverseProcessor == null) {
            if (elementPositionMap == null) {
                return null;
            }
            MutablePosition position = elementPositionMap.get(planningValue);
            if (position == null) {
                return null;
            }
            return position.getEntity();
        }
        return externalizedInverseProcessor.getInverseSingleton(planningValue);
    }

    public int getUnassignedCount() {
        return unassignedCount;
    }

    public void setUnassignedCount(int unassignedCount) {
        this.unassignedCount = unassignedCount;
    }

    public boolean isRequiresPositionMap() {
        return requiresPositionMap;
    }

    public void setRequiresPositionMap(boolean requiresPositionMap) {
        this.requiresPositionMap = requiresPositionMap;
        if (!requiresPositionMap) {
            elementPositionMap = null;
        }
    }

    public Map<Object, MutablePosition> getElementPositionMap() {
        return elementPositionMap;
    }

    public void setElementPositionMap(Map<Object, MutablePosition> elementPositionMap) {
        this.elementPositionMap = elementPositionMap;
    }

    public ExternalizedIndexVariableProcessor<Solution_> getExternalizedIndexProcessor() {
        return externalizedIndexProcessor;
    }

    public ExternalizedInverseVariableProcessor<Solution_> getExternalizedInverseProcessor() {
        return externalizedInverseProcessor;
    }

    private long aggregateValueRangeSizeFromEntities(Solution_ solution,
            ValueRangeDescriptor<Solution_> valueRangeDescriptor) {
        long total = 0;
        EntityDescriptor<Solution_> entityDescriptor = sourceVariableDescriptor.getEntityDescriptor();
        for (Object entity : entityDescriptor.extractEntities(solution)) {
            CountableValueRange<?> valueRange = (CountableValueRange<?>) valueRangeDescriptor
                    .extractValueRange(solution, entity);
            total += valueRange.getSize();
        }
        return total;
    }

    /**
     * Mutable position to avoid creating new PositionInList objects on the hot path.
     * The actual PositionInList is only created when requested.
     */
    static final class MutablePosition {

        private Object entity;
        private int index;
        private ElementPosition.PositionInList position;

        MutablePosition(Object entity, int index) {
            this.entity = entity;
            this.index = index;
        }

        Object getEntity() {
            return entity;
        }

        void setEntity(Object entity) {
            this.entity = entity;
            this.position = null;
        }

        int getIndex() {
            return index;
        }

        void setIndex(int index) {
            this.index = index;
            this.position = null;
        }

        ElementPosition.PositionInList getPosition() {
            if (position == null) {
                position = ElementPosition.of(entity, index);
            }
            return position;
        }

        @Override
        public String toString() {
            return entity + "[" + index + "]";
        }
    }
}
