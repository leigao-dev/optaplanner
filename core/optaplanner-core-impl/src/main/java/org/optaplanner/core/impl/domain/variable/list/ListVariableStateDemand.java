package org.optaplanner.core.impl.domain.variable.list;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.supply.AbstractVariableDescriptorBasedDemand;
import org.optaplanner.core.impl.domain.variable.supply.SupplyManager;

/**
 * Demand for a unified list variable state supply.
 * <p>
 * This demand creates a {@link ListVariableStateSupply} that provides
 * both index and inverse tracking for list variable elements,
 * along with O(1) unassigned element counting.
 */
public final class ListVariableStateDemand<Solution_>
        extends AbstractVariableDescriptorBasedDemand<Solution_, ListVariableStateSupply<Solution_, Object, Object>> {

    public ListVariableStateDemand(ListVariableDescriptor<Solution_> sourceVariableDescriptor) {
        super(sourceVariableDescriptor);
    }

    @Override
    public ListVariableStateSupply<Solution_, Object, Object> createExternalizedSupply(SupplyManager supplyManager) {
        return new ExternalizedListVariableStateSupply<>((ListVariableDescriptor<Solution_>) variableDescriptor);
    }
}
