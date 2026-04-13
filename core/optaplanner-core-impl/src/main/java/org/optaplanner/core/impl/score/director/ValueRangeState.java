package org.optaplanner.core.impl.score.director;

import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.api.domain.valuerange.ValueRange;
import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.impl.domain.valuerange.buildin.composite.NullableCountableValueRange;
import org.optaplanner.core.impl.domain.valuerange.descriptor.AbstractValueRangeDescriptor;
import org.optaplanner.core.impl.domain.valuerange.sort.SelectionSorterAdapter;
import org.optaplanner.core.impl.domain.valuerange.sort.SortableValueRange;
import org.optaplanner.core.impl.domain.variable.descriptor.GenuineVariableDescriptor;
import org.optaplanner.core.impl.heuristic.selector.common.ReachableValues;
import org.optaplanner.core.impl.heuristic.selector.common.ReachableValues.ReachableItemValue;
import org.optaplanner.core.impl.heuristic.selector.common.ReachableValues.ReachableValuesIndex;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionSorter;

/**
 * Caches the value range state for a single {@link AbstractValueRangeDescriptor}.
 * <p>
 * This class manages:
 * <ul>
 * <li>Solution-level value range caching with dual sorting support</li>
 * <li>Entity-level value range caching with deduplication and dual sorting</li>
 * <li>ReachableValues structure for list variables</li>
 * </ul>
 *
 * @param <Solution_> the solution type
 * @param <Entity_> the entity type
 * @param <Value_> the value type
 */
final class ValueRangeState<Solution_, Entity_, Value_> {

    private final AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor;
    private final Solution_ cachedWorkingSolution;
    private final ScoreDirector<Solution_> scoreDirector;

    // Solution related fields - dual sorting cache
    private ValueRangeItem<Solution_, Entity_, ValueRange<Value_>, Value_> fromSolutionItem;
    private Map<Value_, Integer> fromSolutionValueIndexMap;

    // Entity related fields - dual sorting cache per entity
    private Map<Entity_, ValueRangeItem<Solution_, Entity_, ValueRange<Value_>, Value_>> fromEntityMap;
    private Map<HashedValueRange<Value_>, Entity_> valueRangeDeduplicationCache;

    // ReachableValues related field
    private ReachableValues<Entity_, Value_> reachableValues;

    ValueRangeState(AbstractValueRangeDescriptor<Solution_> valueRangeDescriptor, Solution_ cachedWorkingSolution,
            ScoreDirector<Solution_> scoreDirector) {
        this.valueRangeDescriptor = Objects.requireNonNull(valueRangeDescriptor);
        this.cachedWorkingSolution = Objects.requireNonNull(cachedWorkingSolution);
        this.scoreDirector = scoreDirector; // may be null during initialization
    }

    // ************************************************************************
    // Solution-level methods
    // ************************************************************************

    public ValueRange<Value_> getFromSolution() {
        return getFromSolution(cachedWorkingSolution, null);
    }

    public ValueRange<Value_> getFromSolution(Solution_ solution) {
        return getFromSolution(solution, null);
    }

    @SuppressWarnings("unchecked")
    public ValueRange<Value_> getFromSolution(Solution_ solution, SelectionSorter<Solution_, Value_> sorter) {
        if (solution != cachedWorkingSolution) {
            // Different solution, extract without caching
            var valueRange = extractValueRange(solution);
            return sortValueRange(valueRange, sorter);
        }

        // No item yet, set the left side by default
        if (fromSolutionItem == null) {
            var valueRange = extractValueRange(cachedWorkingSolution);
            var sortedValueRange = sortValueRange(valueRange, sorter);
            fromSolutionItem = ValueRangeItem.ofLeft(null, sortedValueRange, sorter);
            fromSolutionValueIndexMap =
                    buildIndexMap(sortedValueRange.createOriginalIterator(), (int) sortedValueRange.getSize());
            return sortedValueRange;
        }

        var valueRange = pickValueBySorter(fromSolutionItem, sorter, null);
        if (valueRange != null) {
            return valueRange;
        }

        // If the left sorter is null and the given sorter is not, replace the left value with a sorted one
        if (fromSolutionItem.leftSorter() == null && sorter != null) {
            var sortedValueRange = sortValueRange(Objects.requireNonNull(fromSolutionItem.leftItem()), sorter);
            fromSolutionItem = ValueRangeItem.of(null, sortedValueRange, sorter, fromSolutionItem.rightItem(),
                    fromSolutionItem.rightSorter());
            fromSolutionValueIndexMap =
                    buildIndexMap(sortedValueRange.createOriginalIterator(), (int) sortedValueRange.getSize());
            return sortedValueRange;
        } else if (fromSolutionItem.rightItem() == null) {
            var sortedValueRange = sortValueRange(Objects.requireNonNull(fromSolutionItem.leftItem()), sorter);
            fromSolutionItem = ValueRangeItem.of(null, fromSolutionItem.leftItem(), fromSolutionItem.leftSorter(),
                    sortedValueRange, sorter);
            return sortedValueRange;
        } else {
            throw new IllegalStateException(
                    "Impossible state: the value range (%s) with sorter (%s) does not align with the existing ascending (%s) and descending (%s) sorters."
                            .formatted(valueRangeDescriptor, sorter, fromSolutionItem.leftSorter(),
                                    fromSolutionItem.rightSorter()));
        }
    }

    private Map<Value_, Integer> getIndexMapFromSolution() {
        if (fromSolutionValueIndexMap == null) {
            getFromSolution();
        }
        return fromSolutionValueIndexMap;
    }

    // ************************************************************************
    // Entity-level methods
    // ************************************************************************

    public ValueRange<Value_> getFromEntity(Entity_ entity) {
        return getFromEntity(entity, null);
    }

    @SuppressWarnings("unchecked")
    public ValueRange<Value_> getFromEntity(Entity_ entity, SelectionSorter<Solution_, Value_> sorter) {
        var entityMap = ensureEntityMapIsInitialized();
        var item = entityMap.get(entity);

        // No item yet, set the left side by default
        if (item == null) {
            var newItem = buildEntityValueRangeItem(entity, sorter);
            entityMap.put(entity, newItem);
            if (newItem.entity() != null && newItem.leftItem() == null && newItem.rightItem() == null) {
                // Placeholder for another entity
                return getFromEntity(Objects.requireNonNull(newItem.entity()), sorter);
            }
            return Objects.requireNonNull(newItem.leftItem());
        }

        var valueRange = pickValueBySorter(item, sorter, (p, s) -> getFromEntity(p, s));
        if (valueRange != null) {
            return valueRange;
        }

        if (item.leftSorter() == null && sorter != null) {
            var newItem = ValueRangeItem.of(entity, sortValueRange(Objects.requireNonNull(item.leftItem()), sorter), sorter,
                    item.rightItem(), item.rightSorter());
            entityMap.put(entity, newItem);
            return Objects.requireNonNull(newItem.leftItem());
        } else if (item.rightItem() == null) {
            var newItem = ValueRangeItem.of(entity, item.leftItem(), item.leftSorter(),
                    sortValueRange(Objects.requireNonNull(item.leftItem()), sorter), sorter);
            entityMap.put(entity, newItem);
            return Objects.requireNonNull(newItem.rightItem());
        } else {
            throw new IllegalStateException(
                    "Impossible state: the value range (%s) with sorter (%s) does not align with the existing ascending (%s) and descending (%s) sorters."
                            .formatted(valueRangeDescriptor, sorter, item.leftSorter(), item.rightSorter()));
        }
    }

    private Map<Entity_, ValueRangeItem<Solution_, Entity_, ValueRange<Value_>, Value_>> ensureEntityMapIsInitialized() {
        if (fromEntityMap == null) {
            fromEntityMap = new IdentityHashMap<>();
            valueRangeDeduplicationCache = new HashMap<>();
        }
        return fromEntityMap;
    }

    private ValueRangeItem<Solution_, Entity_, ValueRange<Value_>, Value_> buildEntityValueRangeItem(Entity_ entity,
            SelectionSorter<Solution_, Value_> sorter) {
        var valueRange = fetchValueRangeFromEntity(entity, sorter);
        var entityMatch = findEntityMatch(entity, valueRange);
        if (entityMatch != null) {
            return ValueRangeItem.ofEntity(entityMatch);
        }
        return ValueRangeItem.ofLeft(entity, valueRange, sorter);
    }

    @SuppressWarnings("unchecked")
    private ValueRange<Value_> fetchValueRangeFromEntity(Entity_ entity,
            SelectionSorter<Solution_, Value_> sorter) {
        ValueRange<?> extractedValueRange =
                valueRangeDescriptor.extractValuesFromEntity(cachedWorkingSolution, entity);
        var valueRange = valueRangeDescriptor.isAddNullInValueRange()
                ? (ValueRange<Value_>) new NullableCountableValueRange<>((CountableValueRange<?>) extractedValueRange)
                : (ValueRange<Value_>) extractedValueRange;
        return sortValueRange(valueRange, sorter);
    }

    private Entity_ findEntityMatch(Entity_ entity, ValueRange<Value_> valueRange) {
        var hashedValueRange = HashedValueRange.of(valueRange);
        var fromEntity = valueRangeDeduplicationCache.get(hashedValueRange);
        if (fromEntity == null) {
            valueRangeDeduplicationCache.put(hashedValueRange, entity);
            return null;
        }
        return fromEntity;
    }

    // ************************************************************************
    // Sorting methods
    // ************************************************************************

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private ValueRange<Value_> sortValueRange(ValueRange<Value_> originalValueRange,
            SelectionSorter<Solution_, Value_> sorter) {
        if (sorter == null) {
            return originalValueRange;
        }
        if (scoreDirector == null) {
            throw new IllegalStateException(
                    "Impossible state: value range (%s) on planning solution (%s) requires sorting but no ScoreDirector is available."
                            .formatted(valueRangeDescriptor, cachedWorkingSolution));
        }
        if (!(originalValueRange instanceof SortableValueRange sortableValueRange)) {
            throw new IllegalStateException("Impossible state: value range (%s) on planning solution (%s) is not sortable."
                    .formatted(valueRangeDescriptor, cachedWorkingSolution));
        }
        return sortableValueRange.sort(SelectionSorterAdapter.of(scoreDirector, sorter));
    }

    private <Type_> Type_ pickValueBySorter(ValueRangeItem<Solution_, Entity_, Type_, Value_> item,
            SelectionSorter<Solution_, Value_> sorter,
            BiFunction<Entity_, SelectionSorter<Solution_, Value_>, Type_> placeholderFunction) {
        // Verify whether it serves as a placeholder to another value range
        if (item.leftItem() == null && item.rightItem() == null && placeholderFunction != null) {
            var placeholder = item.entity();
            if (placeholder == null) {
                throw new IllegalStateException("Impossible state: the placeholder is null and no value ranges are found.");
            }
            return placeholderFunction.apply(placeholder, sorter);
        } else if (item.leftItem() != null && (sorter == null || Objects.equals(item.leftSorter(), sorter))) {
            return item.leftItem();
        } else if (item.rightItem() != null && Objects.equals(item.rightSorter(), sorter)) {
            return item.rightItem();
        }
        return null;
    }

    // ************************************************************************
    // ReachableValues methods
    // ************************************************************************

    public ReachableValues<Entity_, Value_> getReachableValues(GenuineVariableDescriptor<Solution_> variableDescriptor) {
        return getReachableValues(variableDescriptor, null);
    }

    public ReachableValues<Entity_, Value_> getReachableValues(GenuineVariableDescriptor<Solution_> variableDescriptor,
            SelectionSorter<Solution_, Value_> sorter) {
        if (reachableValues == null) {
            reachableValues = fetchReachableValues(variableDescriptor, sorter);
        }
        return reachableValues;
    }

    @SuppressWarnings("unchecked")
    private ReachableValues<Entity_, Value_> fetchReachableValues(GenuineVariableDescriptor<Solution_> variableDescriptor,
            SelectionSorter<Solution_, Value_> sorter) {
        var entityDescriptor = variableDescriptor.getEntityDescriptor();
        var entityList = (List<Entity_>) entityDescriptor.extractEntities(cachedWorkingSolution);
        var entityIndexMap = buildIndexMap(entityList.iterator(), entityList.size());
        var entityIndexItem = new ReachableValuesIndex<>(entityIndexMap, entityList);

        var valueList = getFromSolution();
        var valueIndexMap = buildIndexMap(valueList.createOriginalIterator(), (int) valueList.getSize());
        var valueListSize = valueList.getSize();
        if (valueListSize > Integer.MAX_VALUE) {
            throw new IllegalStateException(
                    "The structure %s cannot be built for the entity %s (%s) because value range has a size (%d) which is higher than Integer.MAX_VALUE."
                            .formatted(ReachableValues.class.getSimpleName(), entityDescriptor.getEntityClass().getSimpleName(),
                                    variableDescriptor.getVariableName(), valueListSize));
        }

        var expectedTypeOfValue = valueRangeDescriptor.getVariableDescriptor().getVariablePropertyType();
        var reachableValueList = initReachableValueList(valueList, entityList.size());
        var valueIndexItem = new ReachableValuesIndex<>(valueIndexMap, reachableValueList);

        for (var i = 0; i < entityList.size(); i++) {
            var entity = entityList.get(i);
            var entityValueRange = getFromEntity(entity);
            loadEntityValueRange(i, valueIndexMap, entityValueRange, reachableValueList);
        }

        return new ReachableValues<>(entityIndexItem, valueIndexItem, expectedTypeOfValue, sorter,
                valueRangeDescriptor.isAddNullInValueRange());
    }

    // ************************************************************************
    // Utility methods
    // ************************************************************************

    @SuppressWarnings("unchecked")
    private ValueRange<Value_> extractValueRange(Solution_ solution) {
        ValueRange<?> extractedValueRange = valueRangeDescriptor.extractAllValues(Objects.requireNonNull(solution));
        if (valueRangeDescriptor.isAddNullInValueRange()) {
            return (ValueRange<Value_>) new NullableCountableValueRange<>((CountableValueRange<?>) extractedValueRange);
        } else {
            return (ValueRange<Value_>) extractedValueRange;
        }
    }

    private static <Type_> Map<Type_, Integer> buildIndexMap(Iterator<Type_> allValues, int size) {
        Map<Type_, Integer> indexMap = new HashMap<>(size);
        var idx = 0;
        while (allValues.hasNext()) {
            var value = allValues.next();
            if (value == null) {
                continue;
            }
            indexMap.put(value, idx++);
        }
        return indexMap;
    }

    private List<ReachableItemValue<Entity_, Value_>> initReachableValueList(ValueRange<Value_> valueRange,
            int entityListSize) {
        var valuesSize = (int) valueRange.getSize();
        Iterator<Value_> iterator = valueRange.createOriginalIterator();
        var result = new java.util.ArrayList<ReachableItemValue<Entity_, Value_>>(valuesSize);
        var idx = 0;
        while (iterator.hasNext()) {
            var v = iterator.next();
            if (v != null) {
                result.add(new ReachableItemValue<>(idx, v, entityListSize, valuesSize));
                idx++;
            }
        }
        return result;
    }

    private static <Entity_, Value_> void loadEntityValueRange(int entityIndex, Map<Value_, Integer> valueIndexMap,
            ValueRange<Value_> valueRange, List<ReachableItemValue<Entity_, Value_>> reachableValueList) {
        var allValuesBitSet = buildBitSetForValueRange(valueRange, valueIndexMap);
        var valueIndex = allValuesBitSet.nextSetBit(0);
        while (valueIndex >= 0) {
            var item = reachableValueList.get(valueIndex);
            item.addEntity(entityIndex);
            item.addValuesExcept(allValuesBitSet, valueIndex);
            valueIndex = allValuesBitSet.nextSetBit(valueIndex + 1);
        }
    }

    private static <Value_> BitSet buildBitSetForValueRange(ValueRange<Value_> valueRange, Map<Value_, Integer> valueIndexMap) {
        var valueBitSet = new BitSet((int) valueRange.getSize());
        Iterator<Value_> iterator = valueRange.createOriginalIterator();
        while (iterator.hasNext()) {
            var value = iterator.next();
            if (value == null) {
                continue;
            }
            valueBitSet.set(valueIndexMap.get(value));
        }
        return valueBitSet;
    }

    // ************************************************************************
    // Helper classes
    // ************************************************************************

    /**
     * Stores a value range with dual sorting support (left/right for ascending/descending).
     */
    private record ValueRangeItem<Solution_, Entity_, Type_, Value_>(Entity_ entity, Type_ leftItem,
            SelectionSorter<Solution_, Value_> leftSorter,
            Type_ rightItem,
            SelectionSorter<Solution_, Value_> rightSorter) {

        public static <Solution_, Entity_, Type_, Value_> ValueRangeItem<Solution_, Entity_, Type_, Value_>
                ofEntity(Entity_ entity) {
            return new ValueRangeItem<>(entity, null, null, null, null);
        }

        public static <Solution_, Entity_, Type_, Value_> ValueRangeItem<Solution_, Entity_, Type_, Value_>
                ofLeft(Entity_ entity, Type_ leftItem, SelectionSorter<Solution_, Value_> leftSorter) {
            return new ValueRangeItem<>(entity, leftItem, leftSorter, null, null);
        }

        public static <Solution_, Entity_, Type_, Value_> ValueRangeItem<Solution_, Entity_, Type_, Value_> of(
                Entity_ entity, Type_ leftItem, SelectionSorter<Solution_, Value_> leftSorter,
                Type_ rightItem, SelectionSorter<Solution_, Value_> rightSorter) {
            return new ValueRangeItem<>(entity, leftItem, leftSorter, rightItem, rightSorter);
        }
    }

    /**
     * A record that holds a reference to {@link ValueRange} and a precomputed hash.
     */
    record HashedValueRange<T>(ValueRange<T> item, int hash) {

        public static <Value_> HashedValueRange<Value_> of(ValueRange<Value_> valueRange) {
            return new HashedValueRange<>(valueRange, valueRange.hashCode());
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof HashedValueRange<?> that)) {
                return false;
            }
            return hash == that.hash && Objects.equals(item, that.item);
        }
    }

}
