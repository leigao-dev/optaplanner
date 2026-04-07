package org.optaplanner.core.impl.domain.variable.list;

import java.util.Objects;

import org.optaplanner.core.impl.domain.variable.index.IndexShadowVariableDescriptor;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * Processor for externalizing index shadow variable updates.
 * <p>
 * When an index shadow variable is defined on the entity class,
 * this processor writes index changes directly to the entity's shadow field,
 * triggering appropriate before/after variable changed events.
 */
class ExternalizedIndexVariableProcessor<Solution_> {

    protected final IndexShadowVariableDescriptor<Solution_> shadowVariableDescriptor;

    public ExternalizedIndexVariableProcessor(IndexShadowVariableDescriptor<Solution_> shadowVariableDescriptor) {
        this.shadowVariableDescriptor = shadowVariableDescriptor;
    }

    public void addElement(InnerScoreDirector<Solution_, ?> scoreDirector, Object element, int index) {
        Integer oldIndex = shadowVariableDescriptor.getValue(element);
        if (!Objects.equals(oldIndex, index)) {
            scoreDirector.beforeVariableChanged(shadowVariableDescriptor, element);
            shadowVariableDescriptor.setValue(element, index);
            scoreDirector.afterVariableChanged(shadowVariableDescriptor, element);
        }
    }

    public void unassignElement(InnerScoreDirector<Solution_, ?> scoreDirector, Object element) {
        Integer oldIndex = shadowVariableDescriptor.getValue(element);
        if (oldIndex != null) {
            scoreDirector.beforeVariableChanged(shadowVariableDescriptor, element);
            shadowVariableDescriptor.setValue(element, null);
            scoreDirector.afterVariableChanged(shadowVariableDescriptor, element);
        }
    }

    public Integer getIndex(Object element) {
        return shadowVariableDescriptor.getValue(element);
    }
}
