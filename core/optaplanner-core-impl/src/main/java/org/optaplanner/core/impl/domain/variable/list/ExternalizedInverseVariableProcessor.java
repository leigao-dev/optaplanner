package org.optaplanner.core.impl.domain.variable.list;

import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.inverserelation.InverseRelationShadowVariableDescriptor;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * Processor for externalizing inverse relation shadow variable updates.
 * <p>
 * When an inverse relation shadow variable is defined on the entity class,
 * this processor writes inverse changes directly to the entity's shadow field,
 * triggering appropriate before/after variable changed events.
 */
class ExternalizedInverseVariableProcessor<Solution_> {

    protected final InverseRelationShadowVariableDescriptor<Solution_> shadowVariableDescriptor;
    protected final ListVariableDescriptor<Solution_> sourceVariableDescriptor;

    public ExternalizedInverseVariableProcessor(
            InverseRelationShadowVariableDescriptor<Solution_> shadowVariableDescriptor,
            ListVariableDescriptor<Solution_> sourceVariableDescriptor) {
        this.shadowVariableDescriptor = shadowVariableDescriptor;
        this.sourceVariableDescriptor = sourceVariableDescriptor;
    }

    public void addElement(InnerScoreDirector<Solution_, ?> scoreDirector, Object entity, Object element) {
        Object oldInverse = shadowVariableDescriptor.getValue(element);
        if (oldInverse != entity) {
            scoreDirector.beforeVariableChanged(shadowVariableDescriptor, element);
            shadowVariableDescriptor.setValue(element, entity);
            scoreDirector.afterVariableChanged(shadowVariableDescriptor, element);
        }
    }

    public void unassignElement(InnerScoreDirector<Solution_, ?> scoreDirector, Object element) {
        Object oldInverse = shadowVariableDescriptor.getValue(element);
        if (oldInverse != null) {
            scoreDirector.beforeVariableChanged(shadowVariableDescriptor, element);
            shadowVariableDescriptor.setValue(element, null);
            scoreDirector.afterVariableChanged(shadowVariableDescriptor, element);
        }
    }

    public Object getInverseSingleton(Object element) {
        return shadowVariableDescriptor.getValue(element);
    }
}
