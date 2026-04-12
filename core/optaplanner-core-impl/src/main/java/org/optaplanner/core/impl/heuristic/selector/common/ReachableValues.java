package org.optaplanner.core.impl.heuristic.selector.common;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.valuerange.buildin.composite.CompositeCountableValueRange;
import org.optaplanner.core.impl.domain.valuerange.descriptor.FromEntityPropertyValueRangeDescriptor;
import org.optaplanner.core.impl.domain.valuerange.descriptor.ValueRangeDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * This class records the relationship between each planning value and all entities that include the related value
 * within its value range.
 *
 * @param <Entity_> the entity type
 * @param <Value_> the value type
 * @see FromEntityPropertyValueRangeDescriptor
 */
public final class ReachableValues<Entity_, Value_> {

    private final ReachableValuesIndex<Entity_, Entity_> entitiesIndex;
    private final ReachableValuesIndex<Value_, ReachableItemValue<Entity_, Value_>> valuesIndex;
    private final Class<?> expectedSupertypeOfValue;
    private final SelectionSorter<?, Value_> valueRangeSorter;
    private final boolean acceptsNullValue;
    private List<Entity_>[] onDemandRandomAccessEntity;
    private List<Value_>[] onDemandRandomAccessValue;
    private ReachableItemValue<Entity_, Value_> firstCachedObject;
    private ReachableItemValue<Entity_, Value_> secondCachedObject;

    @SuppressWarnings("unchecked")
    public ReachableValues(ReachableValuesIndex<Entity_, Entity_> entitiesIndex,
            ReachableValuesIndex<Value_, ReachableItemValue<Entity_, Value_>> valuesIndex,
            Class<?> expectedSupertypeOfValue, SelectionSorter<?, Value_> valueRangeSorter, boolean acceptsNullValue) {
        this.entitiesIndex = entitiesIndex;
        this.valuesIndex = valuesIndex;
        this.expectedSupertypeOfValue = expectedSupertypeOfValue;
        this.valueRangeSorter = valueRangeSorter;
        this.acceptsNullValue = acceptsNullValue;
        clear();
    }

    /**
     * Builds a {@code ReachableValues} instance from a list variable descriptor and score director.
     * This factory method adapts Timefold's ValueRangeManager.getReachableValues() for OptaPlanner.
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static <Solution_, Entity_, Value_> ReachableValues<Entity_, Value_> of(
            ListVariableDescriptor<Solution_> listVariableDescriptor,
            InnerScoreDirector<Solution_, ?> scoreDirector,
            SelectionSorter<Solution_, Value_> sorter) {
        EntityDescriptor<Solution_> entityDescriptor = listVariableDescriptor.getEntityDescriptor();
        Solution_ workingSolution = scoreDirector.getWorkingSolution();
        List<Entity_> entityList = (List<Entity_>) entityDescriptor.extractEntities(workingSolution);
        Map<Entity_, Integer> entityIndexMap = buildIndexMap(entityList.iterator(), entityList.size());
        ReachableValuesIndex<Entity_, Entity_> entityIndexItem = new ReachableValuesIndex<>(entityIndexMap, entityList);

        ValueRangeDescriptor<Solution_> valueRangeDescriptor = listVariableDescriptor.getValueRangeDescriptor();
        CompositeCountableValueRange<Value_> compositeValueRange =
                (CompositeCountableValueRange<Value_>) ((FromEntityPropertyValueRangeDescriptor<Solution_>) valueRangeDescriptor)
                        .extractAllValues(workingSolution);
        long valueListSize = compositeValueRange.getSize();
        if (valueListSize > Integer.MAX_VALUE) {
            throw new IllegalStateException("The value range size (%d) exceeds Integer.MAX_VALUE."
                    .formatted(valueListSize));
        }
        Iterator<Value_> valueIterator = compositeValueRange.createOriginalIterator();
        Map<Value_, Integer> valueIndexMap = buildIndexMap(valueIterator, (int) valueListSize);

        List<ReachableItemValue<Entity_, Value_>> reachableValueList =
                initReachableValueList(compositeValueRange, entityList.size(), valueIndexMap);

        for (int i = 0; i < entityList.size(); i++) {
            Entity_ entity = entityList.get(i);
            CountableValueRange<Value_> entityValueRange = (CountableValueRange<Value_>) valueRangeDescriptor
                    .extractValueRange(workingSolution, entity);
            loadEntityValueRange(i, valueIndexMap, entityValueRange, reachableValueList);
        }

        SelectionSorter<?, Value_> sorterAdapter = sorter;
        ReachableValuesIndex<Value_, ReachableItemValue<Entity_, Value_>> valueIndexItem =
                new ReachableValuesIndex<>(valueIndexMap, reachableValueList);
        Class<?> expectedTypeOfValue = listVariableDescriptor.getVariablePropertyType();
        boolean acceptsNull =
                ((FromEntityPropertyValueRangeDescriptor<Solution_>) valueRangeDescriptor).isAddNullInValueRange();
        return new ReachableValues<>(entityIndexItem, valueIndexItem, expectedTypeOfValue, sorterAdapter, acceptsNull);
    }

    @SuppressWarnings("unchecked")
    private static <Type_> Map<Type_, Integer> buildIndexMap(Iterator<Type_> allValues, int size) {
        Map<Type_, Integer> indexMap = new HashMap<>(size);
        int idx = 0;
        while (allValues.hasNext()) {
            Type_ value = allValues.next();
            if (value == null) {
                continue;
            }
            indexMap.put(value, idx++);
        }
        return indexMap;
    }

    @SuppressWarnings("unchecked")
    private static <Entity_, Value_> List<ReachableItemValue<Entity_, Value_>> initReachableValueList(
            CompositeCountableValueRange<Value_> valueRange, int entityListSize, Map<Value_, Integer> valueIndexMap) {
        int valuesSize = valueIndexMap.size();
        List<ReachableItemValue<Entity_, Value_>> result = new ArrayList<>(valuesSize);
        for (Map.Entry<Value_, Integer> entry : valueIndexMap.entrySet()) {
            result.add(new ReachableItemValue<>(entry.getValue(), entry.getKey(), entityListSize, valuesSize));
        }
        return result;
    }

    private static <Entity_, Value_> void loadEntityValueRange(int entityIndex,
            Map<Value_, Integer> valueIndexMap, CountableValueRange<Value_> entityValueRange,
            List<ReachableItemValue<Entity_, Value_>> reachableValueList) {
        Iterator<Value_> it = entityValueRange.createOriginalIterator();
        while (it.hasNext()) {
            Value_ value = it.next();
            if (value == null) {
                continue;
            }
            Integer valueIndex = valueIndexMap.get(value);
            if (valueIndex != null) {
                reachableValueList.get(valueIndex).addEntity(entityIndex);
            }
        }
    }

    private ReachableItemValue<Entity_, Value_> fetchItemValue(Object value) {
        ReachableItemValue<Entity_, Value_> selected = null;
        if (firstCachedObject != null && firstCachedObject.value == value) {
            selected = firstCachedObject;
        } else if (secondCachedObject != null && secondCachedObject.value == value) {
            selected = secondCachedObject;
            secondCachedObject = firstCachedObject;
            firstCachedObject = selected;
        }
        if (selected == null) {
            Integer index = valuesIndex.indexMap().get(value);
            if (index == null) {
                return null;
            }
            selected = valuesIndex.allItems().get(index);
            secondCachedObject = firstCachedObject;
            firstCachedObject = selected;
        }
        return selected;
    }

    public List<Entity_> extractEntitiesAsList(Object value) {
        ReachableItemValue<Entity_, Value_> itemValue = fetchItemValue(value);
        if (itemValue == null) {
            return Collections.emptyList();
        }
        List<Entity_> entityList = onDemandRandomAccessEntity[itemValue.ordinal];
        if (entityList == null) {
            entityList = itemValue.getRandomAccessEntityList(entitiesIndex.allItems());
            onDemandRandomAccessEntity[itemValue.ordinal] = entityList;
        }
        return entityList;
    }

    public int getReachableEntitiesSize(Object value) {
        ReachableItemValue<Entity_, Value_> itemValue = fetchItemValue(value);
        if (itemValue == null) {
            return 0;
        }
        return itemValue.getReachableEntitySize();
    }

    @SuppressWarnings("unchecked")
    public List<Value_> extractValuesAsList(Object value) {
        ReachableItemValue<Entity_, Value_> itemValue = fetchItemValue(value);
        if (itemValue == null) {
            return Collections.emptyList();
        }
        List<Value_> valueList = (List<Value_>) onDemandRandomAccessValue[itemValue.ordinal];
        if (valueList == null) {
            valueList = itemValue.getRandomAccessValueList(valuesIndex.allItems(), valueRangeSorter);
            onDemandRandomAccessValue[itemValue.ordinal] = valueList;
        }
        return valueList;
    }

    public Set<Entity_> extractAllEntitiesAsSet() {
        return entitiesIndex.indexMap().keySet();
    }

    public Set<Value_> extractAllValuesAsSet() {
        return valuesIndex.indexMap().keySet();
    }

    public int getSize() {
        return valuesIndex.allItems().size();
    }

    public boolean isEntityReachable(Value_ origin, Entity_ entity) {
        if (entity == null) {
            return true;
        }
        if (origin == null) {
            return acceptsNullValue;
        }
        ReachableItemValue<Entity_, Value_> originItemValue = fetchItemValue(origin);
        if (originItemValue == null) {
            return false;
        }
        Integer entityIndex = entitiesIndex.indexMap().get(entity);
        if (entityIndex == null) {
            throw new IllegalStateException("The entity %s is not indexed.".formatted(entity));
        }
        return originItemValue.containsEntity(entityIndex);
    }

    public boolean isValueReachable(Value_ origin, Value_ otherValue) {
        ReachableItemValue<Entity_, Value_> originItemValue = fetchItemValue(Objects.requireNonNull(origin));
        if (originItemValue == null) {
            return false;
        }
        if (otherValue == null) {
            return acceptsNullValue;
        }
        Integer otherValueIndex = valuesIndex.indexMap().get(Objects.requireNonNull(otherValue));
        if (otherValueIndex == null) {
            return false;
        }
        return originItemValue.containsValue(otherValueIndex);
    }

    public boolean acceptsNullValue() {
        return acceptsNullValue;
    }

    public boolean valueHasMatchingType(Value_ value) {
        return expectedSupertypeOfValue.isAssignableFrom(value.getClass());
    }

    public ReachableValues<Entity_, Value_> copy(SelectionSorter<?, Value_> sorterAdapter) {
        return new ReachableValues<>(entitiesIndex, valuesIndex, expectedSupertypeOfValue, sorterAdapter, acceptsNullValue);
    }

    @SuppressWarnings("unchecked")
    public void clear() {
        firstCachedObject = null;
        secondCachedObject = null;
        int valueCount = valuesIndex.allItems().size();
        this.onDemandRandomAccessEntity = new List[valueCount];
        this.onDemandRandomAccessValue = new List[valueCount];
    }

    public static final class ReachableItemValue<Entity_, Value_> {
        private final int ordinal;
        private final Value_ value;
        private final BitSet entityBitSet;
        private final BitSet valueBitSet;

        public ReachableItemValue(int ordinal, Value_ value, int entityListSize, int valueListSize) {
            this.ordinal = ordinal;
            this.value = value;
            this.entityBitSet = new BitSet(entityListSize);
            this.valueBitSet = new BitSet(valueListSize);
        }

        public void addEntity(int entityIndex) {
            entityBitSet.set(entityIndex);
        }

        public void addValuesExcept(BitSet values, int exceptValueIndex) {
            valueBitSet.or(values);
            valueBitSet.clear(exceptValueIndex);
        }

        boolean containsEntity(int entityIndex) {
            return entityBitSet.get(entityIndex);
        }

        boolean containsValue(int valueIndex) {
            return valueBitSet.get(valueIndex);
        }

        int getReachableEntitySize() {
            return entityBitSet.cardinality();
        }

        List<Entity_> getRandomAccessEntityList(List<Entity_> allEntities) {
            return new BitSetIndexedList<>(allEntities, entityBitSet);
        }

        @SuppressWarnings("unchecked")
        List<Value_> getRandomAccessValueList(List<ReachableItemValue<Entity_, Value_>> allValues,
                SelectionSorter<?, Value_> valueRangeSorter) {
            List<Value_> valuesList = new BitSetIndexedList<>(allValues, valueBitSet, v -> v.value);
            if (valueRangeSorter != null) {
                ((SelectionSorter) valueRangeSorter).sort(null, valuesList);
            }
            return valuesList;
        }
    }

    public record ReachableValuesIndex<Value_, Type_>(Map<Value_, Integer> indexMap, List<Type_> allItems) {
    }

    private static final class BitSetIndexedList<Type_, Value_> extends AbstractList<Value_> {

        private final Value_[] values;

        @SuppressWarnings("unchecked")
        private BitSetIndexedList(List<Value_> availableValueList, BitSet containedValueIndex) {
            int valueCount = 0;
            int index = containedValueIndex.nextSetBit(0);
            this.values = (Value_[]) new Object[containedValueIndex.cardinality()];
            while (index >= 0) {
                this.values[valueCount++] = availableValueList.get(index);
                index = containedValueIndex.nextSetBit(index + 1);
            }
        }

        @SuppressWarnings("unchecked")
        private BitSetIndexedList(List<Type_> availableValueList, BitSet containedValueIndex,
                Function<Type_, Value_> valueExtractor) {
            int valueCount = 0;
            int index = containedValueIndex.nextSetBit(0);
            this.values = (Value_[]) new Object[containedValueIndex.cardinality()];
            while (index >= 0) {
                this.values[valueCount++] = valueExtractor.apply(availableValueList.get(index));
                index = containedValueIndex.nextSetBit(index + 1);
            }
        }

        @Override
        public Value_ get(int index) {
            return values[index];
        }

        @Override
        public void sort(Comparator<? super Value_> comparator) {
            if (comparator == null) {
                return;
            }
            Arrays.sort(values, comparator);
        }

        @Override
        public int size() {
            return values.length;
        }
    }
}
