package org.optaplanner.core.impl.domain.variable.index;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateDemand;
import org.optaplanner.core.impl.domain.variable.supply.AbstractVariableDescriptorBasedDemand;
import org.optaplanner.core.impl.domain.variable.supply.SupplyManager;

public final class IndexVariableDemand<Solution_>
        extends AbstractVariableDescriptorBasedDemand<Solution_, IndexVariableSupply> {

    public IndexVariableDemand(ListVariableDescriptor<Solution_> sourceVariableDescriptor) {
        super(sourceVariableDescriptor);
    }

    @Override
    public IndexVariableSupply createExternalizedSupply(SupplyManager supplyManager) {
        return supplyManager.demand(new ListVariableStateDemand<>((ListVariableDescriptor<Solution_>) variableDescriptor));
    }

}
