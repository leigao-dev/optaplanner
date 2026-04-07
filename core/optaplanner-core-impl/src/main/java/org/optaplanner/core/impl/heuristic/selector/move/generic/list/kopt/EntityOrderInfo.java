package org.optaplanner.core.impl.heuristic.selector.move.generic.list.kopt;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;

public final class EntityOrderInfo {

    final Object[] entities;
    final int[] offsets;
    final Map<Object, Integer> entityToEntityIndex;

    public <Node_> EntityOrderInfo(Node_[] pickedValues,
            ListVariableStateSupply<?, Object, Object> listVariableStateSupply) {
        ListVariableDescriptor<?> listVariableDescriptor = listVariableStateSupply.getListVariableDescriptor();
        entityToEntityIndex = new IdentityHashMap<>();
        for (int i = 1; i < pickedValues.length && pickedValues[i] != null; i++) {
            Object entity = listVariableStateSupply.getInverseSingleton(pickedValues[i]);
            entityToEntityIndex.computeIfAbsent(entity, entity1 -> entityToEntityIndex.size());
        }
        entities = new Object[entityToEntityIndex.size()];
        offsets = new int[entities.length];
        for (Map.Entry<Object, Integer> entry : entityToEntityIndex.entrySet()) {
            entities[entry.getValue()] = entry.getKey();
        }
        for (int i = 1; i < offsets.length; i++) {
            offsets[i] = offsets[i - 1] + listVariableDescriptor.getListSize(entities[i - 1]);
        }
    }

    public EntityOrderInfo(Object[] entities, Map<Object, Integer> entityToEntityIndex, int[] offsets) {
        this.entities = entities;
        this.entityToEntityIndex = entityToEntityIndex;
        this.offsets = offsets;
    }

    public <Node_> EntityOrderInfo withNewNode(Node_ node,
            ListVariableStateSupply<?, Object, Object> listVariableStateSupply) {
        ListVariableDescriptor<?> listVariableDescriptor = listVariableStateSupply.getListVariableDescriptor();
        Object entity = listVariableStateSupply.getInverseSingleton(node);
        if (entityToEntityIndex.containsKey(entity)) {
            return this;
        } else {
            Object[] newEntities = Arrays.copyOf(entities, entities.length + 1);
            Map<Object, Integer> newEntityToEntityIndex = new IdentityHashMap<>(entityToEntityIndex);
            int[] newOffsets = Arrays.copyOf(offsets, offsets.length + 1);

            newEntities[entities.length] = entity;
            newEntityToEntityIndex.put(entity, entities.length);
            newOffsets[entities.length] =
                    offsets[entities.length - 1] + listVariableDescriptor.getListSize(entities[entities.length - 1]);
            return new EntityOrderInfo(newEntities, newEntityToEntityIndex, newOffsets);
        }
    }

    @SuppressWarnings("unchecked")
    public <Node_> Node_ successor(Node_ object,
            ListVariableStateSupply<?, Object, Object> listVariableStateSupply) {
        ListVariableDescriptor<?> listVariableDescriptor = listVariableStateSupply.getListVariableDescriptor();
        ElementPosition pos = listVariableStateSupply.getElementPosition(object);
        if (pos instanceof ElementPosition.UnassignedElement) {
            throw new IllegalStateException("Cannot get successor of unassigned element: " + object);
        }
        ElementPosition.PositionInList elementPosition = (ElementPosition.PositionInList) pos;
        Object entity = elementPosition.entity();
        int indexInEntityList = elementPosition.index();
        var listVariable = listVariableDescriptor.getListVariable(entity);
        int firstUnpinnedIndex = listVariableDescriptor.getFirstUnpinnedIndex(entity);
        if (indexInEntityList == listVariable.size() - 1) {
            int nextEntityIndex = (entityToEntityIndex.get(entity) + 1) % entities.length;
            Object nextEntity = entities[nextEntityIndex];
            int firstUnpinnedIndexInList = listVariableDescriptor.getFirstUnpinnedIndex(nextEntity);
            return (Node_) listVariableDescriptor.getElement(nextEntity, firstUnpinnedIndexInList);
        } else {
            return (Node_) listVariable.get(indexInEntityList + 1);
        }
    }

    @SuppressWarnings("unchecked")
    public <Node_> Node_ predecessor(Node_ object,
            ListVariableStateSupply<?, Object, Object> listVariableStateSupply) {
        ListVariableDescriptor<?> listVariableDescriptor = listVariableStateSupply.getListVariableDescriptor();
        ElementPosition pos = listVariableStateSupply.getElementPosition(object);
        if (pos instanceof ElementPosition.UnassignedElement) {
            throw new IllegalStateException("Cannot get predecessor of unassigned element: " + object);
        }
        ElementPosition.PositionInList elementPosition = (ElementPosition.PositionInList) pos;
        Object entity = elementPosition.entity();
        int indexInEntityList = elementPosition.index();
        int firstUnpinnedIndexInList = listVariableDescriptor.getFirstUnpinnedIndex(entity);
        if (indexInEntityList == firstUnpinnedIndexInList) {
            // add entities.length to ensure modulo result is positive
            int previousEntityIndex = (entityToEntityIndex.get(entity) - 1 + entities.length) % entities.length;
            var listVariable = listVariableDescriptor.getListVariable(entities[previousEntityIndex]);
            return (Node_) listVariable.get(listVariable.size() - 1);
        } else {
            return (Node_) listVariableDescriptor.getElement(entity, indexInEntityList - 1);
        }
    }

    public <Node_> boolean between(Node_ start, Node_ middle, Node_ end,
            ListVariableStateSupply<?, Object, Object> listVariableStateSupply) {
        ElementPosition startPos = listVariableStateSupply.getElementPosition(start);
        ElementPosition middlePos = listVariableStateSupply.getElementPosition(middle);
        ElementPosition endPos = listVariableStateSupply.getElementPosition(end);

        if (startPos instanceof ElementPosition.UnassignedElement ||
                middlePos instanceof ElementPosition.UnassignedElement ||
                endPos instanceof ElementPosition.UnassignedElement) {
            return false;
        }

        ElementPosition.PositionInList startElementPosition = (ElementPosition.PositionInList) startPos;
        ElementPosition.PositionInList middleElementPosition = (ElementPosition.PositionInList) middlePos;
        ElementPosition.PositionInList endElementPosition = (ElementPosition.PositionInList) endPos;

        int startEntityIndex = entityToEntityIndex.get(startElementPosition.entity());
        int middleEntityIndex = entityToEntityIndex.get(middleElementPosition.entity());
        int endEntityIndex = entityToEntityIndex.get(endElementPosition.entity());

        int startIndex = startElementPosition.index() + offsets[startEntityIndex];
        int middleIndex = middleElementPosition.index() + offsets[middleEntityIndex];
        int endIndex = endElementPosition.index() + offsets[endEntityIndex];

        if (startIndex <= endIndex) {
            // test middleIndex in [startIndex, endIndex]
            return startIndex <= middleIndex && middleIndex <= endIndex;
        } else {
            // test middleIndex in [0, endIndex] or middleIndex in [startIndex, listSize)
            return middleIndex >= startIndex || middleIndex <= endIndex;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        EntityOrderInfo that = (EntityOrderInfo) o;
        return Arrays.equals(entities, that.entities) &&
                Objects.equals(entityToEntityIndex, that.entityToEntityIndex) &&
                Arrays.equals(offsets, that.offsets);
    }

    @Override
    public int hashCode() {
        var result = Objects.hash(entityToEntityIndex);
        result = 31 * result + Arrays.hashCode(entities);
        result = 31 * result + Arrays.hashCode(offsets);
        return result;
    }

    @Override
    public String toString() {
        return "EntityOrderInfo{" +
                "entities=" + Arrays.toString(entities) +
                ", entityToEntityIndex=" + entityToEntityIndex +
                ", offsets=" + Arrays.toString(offsets) +
                '}';
    }
}
