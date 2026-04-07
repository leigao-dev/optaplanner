package org.optaplanner.core.impl.domain.variable.list;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.index.IndexShadowVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.index.IndexVariableSupply;
import org.optaplanner.core.impl.domain.variable.inverserelation.InverseRelationShadowVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.inverserelation.SingletonInverseVariableSupply;

/**
 * Unified supply for list variable state, combining index and inverse tracking.
 * <p>
 * This interface extends both {@link IndexVariableSupply} and {@link SingletonInverseVariableSupply}
 * to provide a single source of truth for list variable element positions.
 * <p>
 * Additionally, it provides O(1) access to the count of unassigned elements,
 * which is critical for accurate probability calculations in destination selectors.
 *
 * @param <Solution_> the solution type
 * @param <Entity_> the entity type
 * @param <Element_> the element type
 */
public interface ListVariableStateSupply<Solution_, Entity_, Element_>
        extends IndexVariableSupply, SingletonInverseVariableSupply {

    /**
     * Returns the number of planning values that are currently not assigned to any entity's list variable.
     *
     * @return >= 0, the count of unassigned elements
     */
    int getUnassignedCount();

    /**
     * Returns the list variable descriptor this supply is for.
     *
     * @return never null
     */
    default ListVariableDescriptor<Solution_> getListVariableDescriptor() {
        return (ListVariableDescriptor<Solution_>) ((ExternalizedListVariableStateSupply<Solution_>) this)
                .getSourceVariableDescriptor();
    }

    /**
     * Connects an externalized index shadow variable processor to this supply.
     * <p>
     * When an index shadow variable is defined on the entity class,
     * this method connects a processor that will write index changes
     * directly to the entity's shadow field.
     *
     * @param shadowVariableDescriptor the index shadow variable descriptor
     */
    void externalize(IndexShadowVariableDescriptor<Solution_> shadowVariableDescriptor);

    /**
     * Connects an externalized inverse shadow variable processor to this supply.
     * <p>
     * When an inverse relation shadow variable is defined on the entity class,
     * this method connects a processor that will write inverse changes
     * directly to the entity's shadow field.
     *
     * @param shadowVariableDescriptor the inverse relation shadow variable descriptor
     */
    void externalize(InverseRelationShadowVariableDescriptor<Solution_> shadowVariableDescriptor);

    /**
     * Returns true if the element is contained in a list variable of any entity.
     *
     * @param element never null
     * @return true if the element is assigned to any entity's list variable
     */
    boolean isAssigned(Element_ element);

    /**
     * Returns true if the element is in a pinned part of a list variable of any entity.
     *
     * @param element never null
     * @return true if the element is in a pinned part of a list variable
     */
    boolean isPinned(Element_ element);

    /**
     * Returns the position of the element in its entity's list variable.
     *
     * @param element never null
     * @return never null
     */
    ElementPosition getElementPosition(Element_ element);

    /**
     * Returns the previous element in the same list, or null if this element is the first.
     *
     * @param element never null
     * @return the previous element, or null if this element is the first in its list
     */
    Element_ getPreviousElement(Element_ element);

    /**
     * Returns the next element in the same list, or null if this element is the last.
     *
     * @param element never null
     * @return the next element, or null if this element is the last in its list
     */
    Element_ getNextElement(Element_ element);
}
