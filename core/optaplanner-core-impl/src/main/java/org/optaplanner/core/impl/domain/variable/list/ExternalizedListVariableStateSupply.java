package org.optaplanner.core.impl.domain.variable.list;

import java.util.List;

import org.optaplanner.core.api.domain.variable.ListVariableListener;
import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.VariableDescriptor;
import org.optaplanner.core.impl.domain.variable.index.IndexShadowVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.inverserelation.InverseRelationShadowVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.listener.SourcedVariableListener;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * Unified supply for list variable state, combining index and inverse tracking.
 * <p>
 * This implementation delegates to {@link ListVariableState} which uses
 * {@link ListVariableState.MutablePosition} to reduce object allocation on the hot path,
 * and implements early termination in {@link #afterListVariableChanged} when positions
 * are unchanged past the affected range.
 */
public class ExternalizedListVariableStateSupply<Solution_> implements
        ListVariableStateSupply<Solution_, Object, Object>,
        SourcedVariableListener<Solution_>,
        ListVariableListener<Solution_, Object, Object> {

    protected final ListVariableDescriptor<Solution_> sourceVariableDescriptor;
    protected final ListVariableState<Solution_> listVariableState;

    public ExternalizedListVariableStateSupply(ListVariableDescriptor<Solution_> sourceVariableDescriptor) {
        this.sourceVariableDescriptor = sourceVariableDescriptor;
        this.listVariableState = new ListVariableState<>(sourceVariableDescriptor);
    }

    @Override
    public VariableDescriptor<Solution_> getSourceVariableDescriptor() {
        return sourceVariableDescriptor;
    }

    @Override
    public void externalize(IndexShadowVariableDescriptor<Solution_> shadowVariableDescriptor) {
        ExternalizedIndexVariableProcessor<Solution_> processor = new ExternalizedIndexVariableProcessor<>(
                shadowVariableDescriptor);
        listVariableState.linkShadowVariable(processor);
    }

    @Override
    public void externalize(InverseRelationShadowVariableDescriptor<Solution_> shadowVariableDescriptor) {
        ExternalizedInverseVariableProcessor<Solution_> processor = new ExternalizedInverseVariableProcessor<>(
                shadowVariableDescriptor,
                sourceVariableDescriptor);
        listVariableState.linkShadowVariable(processor);
    }

    @Override
    public void resetWorkingSolution(ScoreDirector<Solution_> scoreDirector) {
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        listVariableState.initialize(innerScoreDirector);
    }

    @Override
    public void close() {
        listVariableState.setElementPositionMap(null);
        listVariableState.setRequiresPositionMap(true);
    }

    @Override
    public void beforeEntityAdded(ScoreDirector<Solution_> scoreDirector, Object entity) {
    }

    @Override
    public void afterEntityAdded(ScoreDirector<Solution_> scoreDirector, Object entity) {
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);

        for (int index = 0; index < listVariable.size(); index++) {
            Object element = listVariable.get(index);
            listVariableState.addElement(entity, listVariable, element, index, innerScoreDirector);
        }
    }

    @Override
    public void afterListVariableElementUnassigned(ScoreDirector<Solution_> scoreDirector, Object element) {
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        listVariableState.unassignElement(element, innerScoreDirector);
    }

    @Override
    public void beforeListVariableChanged(ScoreDirector<Solution_> scoreDirector, Object entity, int fromIndex, int toIndex) {
    }

    @Override
    public void afterListVariableChanged(ScoreDirector<Solution_> scoreDirector, Object entity, int fromIndex, int toIndex) {
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        int elementCount = listVariable.size();

        // Early termination optimization:
        // If the position is unchanged and we are past the changed range, we can stop.
        for (int index = fromIndex; index < elementCount; index++) {
            boolean positionChanged = listVariableState.changeElement(entity, listVariable, index, innerScoreDirector);
            if (!positionChanged && index >= toIndex) {
                // Position is unchanged and we are past the part of the list that changed.
                // We can terminate the loop prematurely.
                return;
            }
        }
    }

    @Override
    public void beforeEntityRemoved(ScoreDirector<Solution_> scoreDirector, Object entity) {
    }

    @Override
    public void afterEntityRemoved(ScoreDirector<Solution_> scoreDirector, Object entity) {
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        listVariableState.removeEntity(entity, listVariable, innerScoreDirector);
    }

    @Override
    public Integer getIndex(Object element) {
        return listVariableState.getIndex(element);
    }

    @Override
    public Object getInverseSingleton(Object element) {
        return listVariableState.getInverseSingleton(element);
    }

    @Override
    public int getUnassignedCount() {
        return listVariableState.getUnassignedCount();
    }

    @Override
    public boolean isAssigned(Object element) {
        return getInverseSingleton(element) != null;
    }

    @Override
    public boolean isPinned(Object element) {
        if (!sourceVariableDescriptor.supportsPinning()) {
            return false;
        }
        Object entity = getInverseSingleton(element);
        if (entity == null) {
            return false;
        }
        Integer index = getIndex(element);
        if (index == null) {
            return false;
        }
        return sourceVariableDescriptor.isElementPinned(null, entity, index);
    }

    @Override
    public ElementPosition getElementPosition(Object element) {
        return listVariableState.getElementPosition(element);
    }

    @Override
    public Object getPreviousElement(Object element) {
        Object entity = getInverseSingleton(element);
        if (entity == null) {
            return null;
        }
        Integer index = getIndex(element);
        if (index == null || index == 0) {
            return null;
        }
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        return listVariable.get(index - 1);
    }

    @Override
    public Object getNextElement(Object element) {
        Object entity = getInverseSingleton(element);
        if (entity == null) {
            return null;
        }
        Integer index = getIndex(element);
        if (index == null) {
            return null;
        }
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        if (index >= listVariable.size() - 1) {
            return null;
        }
        return listVariable.get(index + 1);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + sourceVariableDescriptor.getVariableName() + ")";
    }
}
