package org.optaplanner.core.impl.domain.variable.list;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * A supertype for {@link PositionInList} and {@link UnassignedElement}.
 * <p>
 * In OptaPlanner, list variables support unassigned values through
 * {@link org.optaplanner.core.api.domain.variable.PlanningListVariable#allowsUnassignedValues()}.
 * This introduces null into user code.
 * Therefore, we introduce {@link UnassignedElement} to represent this null value,
 * and user code must explicitly decide how to handle this case.
 * If user code already guarantees that unassigned values will never appear,
 * {@link #ensureAssigned()} can be used to avoid instanceof checks and casting.
 */
public interface ElementPosition {

    /**
     * Create a new instance of {@link PositionInList}.
     *
     * @param entity Entity whose list variable contains the value.
     * @param index 0 or higher
     * @return never null
     */
    static PositionInList of(Object entity, int index) {
        return new PositionInList(entity, index);
    }

    /**
     * Returns a singleton instance of {@link UnassignedElement}.
     *
     * @return never null
     */
    static UnassignedElement unassigned() {
        return UnassignedElement.INSTANCE;
    }

    /**
     * Returns {@link PositionInList} if this position is assigned, otherwise throws an exception.
     *
     * @return Position of the value in an entity's list variable.
     * @throws IllegalStateException If this position is unassigned.
     */
    default PositionInList ensureAssigned() {
        return ensureAssigned(() -> "Unexpected unassigned position.");
    }

    /**
     * Returns {@link PositionInList} if this position is assigned, otherwise throws an exception.
     *
     * @param messageSupplier The message to give the exception.
     * @return Position of the value in an entity's list variable.
     * @throws IllegalStateException If this position is unassigned.
     */
    PositionInList ensureAssigned(Supplier<String> messageSupplier);

    /**
     * Uniquely identifies the position of a value in a list variable.
     * Instances can be created by {@link ElementPosition#of(Object, int)}.
     * <p>
     * Within that one list, the index is unique for each value and therefore the instances are comparable.
     * Comparing them between different lists has no meaning.
     */
    final class PositionInList implements ElementPosition, Comparable<PositionInList> {
        private final Object entity;
        private final int index;

        public PositionInList(Object entity, int index) {
            this.entity = entity;
            this.index = index;
        }

        public Object entity() {
            return entity;
        }

        public int index() {
            return index;
        }

        @Override
        public PositionInList ensureAssigned(Supplier<String> messageSupplier) {
            return this;
        }

        @Override
        public int compareTo(PositionInList other) {
            return Integer.compare(index, other.index);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o)
                return true;
            if (o == null || getClass() != o.getClass())
                return false;
            PositionInList that = (PositionInList) o;
            return index == that.index && Objects.equals(entity, that.entity);
        }

        @Override
        public int hashCode() {
            return Objects.hash(entity, index);
        }

        @Override
        public String toString() {
            return entity + "[" + index + "]";
        }
    }

    /**
     * Represents an element that is not assigned to any entity's list variable.
     */
    final class UnassignedElement implements ElementPosition {

        static final UnassignedElement INSTANCE = new UnassignedElement();

        private UnassignedElement() {
        }

        @Override
        public PositionInList ensureAssigned(Supplier<String> messageSupplier) {
            throw new IllegalStateException(messageSupplier.get());
        }

        @Override
        public boolean equals(Object o) {
            return this == o || o != null && getClass() == o.getClass();
        }

        @Override
        public int hashCode() {
            return 0;
        }

        @Override
        public String toString() {
            return "UnassignedElement";
        }
    }
}
