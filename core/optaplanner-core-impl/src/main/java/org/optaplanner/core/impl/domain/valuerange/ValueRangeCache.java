package org.optaplanner.core.impl.domain.valuerange;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.optaplanner.core.impl.heuristic.selector.common.iterator.CachedListRandomIterator;

/**
 * Caches values from value ranges with automatic deduplication.
 * Provides fast random access (via List) and fast lookup (via Set).
 *
 * <p>
 * This class is inspired by Timefold's ValueRangeCache implementation
 * to ensure semantic alignment between OptaPlanner and Timefold.
 *
 * @param <Value_> the value type
 */
public final class ValueRangeCache<Value_> implements Iterable<Value_> {

    /**
     * Creates a new ValueRangeCache with the expected size.
     *
     * @param size the expected number of values
     * @param <Value_> the value type
     * @return never null
     */
    public static <Value_> ValueRangeCache<Value_> of(int size) {
        return new ValueRangeCache<>(size, new HashSet<>(size));
    }

    /**
     * Creates a new ValueRangeCache from a collection.
     *
     * @param collection never null
     * @param <Value_> the value type
     * @return never null
     */
    public static <Value_> ValueRangeCache<Value_> of(Collection<Value_> collection) {
        return new ValueRangeCache<>(collection, new HashSet<>(collection.size()));
    }

    /**
     * Creates a new ValueRangeCache from a list and a set.
     *
     * @param valuesWithFastRandomAccess never null
     * @param valuesWithFastLookup never null
     * @param <Value_> the value type
     * @return never null
     */
    public static <Value_> ValueRangeCache<Value_> of(List<Value_> valuesWithFastRandomAccess,
            Set<Value_> valuesWithFastLookup) {
        return new ValueRangeCache<>(valuesWithFastRandomAccess, valuesWithFastLookup);
    }

    private final List<Value_> valuesWithFastRandomAccess;
    private final Set<Value_> valuesWithFastLookup;

    private ValueRangeCache(int size, Set<Value_> emptyCacheSet) {
        this.valuesWithFastRandomAccess = new ArrayList<>(size);
        this.valuesWithFastLookup = emptyCacheSet;
    }

    private ValueRangeCache(Collection<Value_> collection, Set<Value_> emptyCacheSet) {
        this.valuesWithFastRandomAccess = new ArrayList<>(collection);
        this.valuesWithFastLookup = emptyCacheSet;
        this.valuesWithFastLookup.addAll(valuesWithFastRandomAccess);
    }

    private ValueRangeCache(List<Value_> valuesWithFastRandomAccess, Set<Value_> valuesWithFastLookup) {
        this.valuesWithFastRandomAccess = valuesWithFastRandomAccess;
        this.valuesWithFastLookup = valuesWithFastLookup;
    }

    /**
     * Adds a value to the cache if it's not already present.
     * This method automatically handles deduplication.
     *
     * @param value may be null
     */
    public void add(Value_ value) {
        if (valuesWithFastLookup.add(value)) {
            valuesWithFastRandomAccess.add(value);
        }
    }

    /**
     * Gets the value at the specified index.
     *
     * @param index the index
     * @return never null
     * @throws IndexOutOfBoundsException if index is out of bounds
     */
    public Value_ get(int index) {
        if (index < 0 || index >= valuesWithFastRandomAccess.size()) {
            throw new IndexOutOfBoundsException("Index: %d, Size: %d".formatted(index, valuesWithFastRandomAccess.size()));
        }
        return valuesWithFastRandomAccess.get(index);
    }

    /**
     * Checks if the cache contains the specified value.
     *
     * @param value may be null
     * @return true if the cache contains the value
     */
    public boolean contains(Value_ value) {
        return valuesWithFastLookup.contains(value);
    }

    /**
     * Returns the number of values in the cache.
     *
     * @return the size
     */
    public long getSize() {
        return valuesWithFastRandomAccess.size();
    }

    /**
     * Returns an iterator over the values in their original order.
     * The iterator terminates when the last value is reached.
     *
     * @return never null
     */
    @Override
    public Iterator<Value_> iterator() {
        return valuesWithFastRandomAccess.iterator();
    }

    /**
     * Returns an iterator that produces values in random order.
     * The iterator does not terminate.
     *
     * @param workingRandom never null
     * @return never null
     */
    public Iterator<Value_> iterator(java.util.Random workingRandom) {
        return new CachedListRandomIterator<>(valuesWithFastRandomAccess, workingRandom);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ValueRangeCache<?> that)) {
            return false;
        }
        return valuesWithFastRandomAccess.equals(that.valuesWithFastRandomAccess);
    }

    @Override
    public int hashCode() {
        return valuesWithFastRandomAccess.hashCode();
    }

    @Override
    public String toString() {
        return valuesWithFastRandomAccess.toString();
    }

}
