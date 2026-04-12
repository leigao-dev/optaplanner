package org.optaplanner.core.impl.domain.variable.list;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.optaplanner.core.api.domain.valuerange.CountableValueRange;
import org.optaplanner.core.api.domain.variable.ListVariableListener;
import org.optaplanner.core.api.score.director.ScoreDirector;
import org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor;
import org.optaplanner.core.impl.domain.valuerange.descriptor.EntityIndependentValueRangeDescriptor;
import org.optaplanner.core.impl.domain.valuerange.descriptor.ValueRangeDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.descriptor.VariableDescriptor;
import org.optaplanner.core.impl.domain.variable.index.IndexShadowVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.inverserelation.InverseRelationShadowVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.listener.SourcedVariableListener;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * Unified supply for list variable state, combining index and inverse tracking.
 * <p>
 * This implementation replaces both {@link ExternalizedIndexVariableSupply}
 * and {@link ExternalizedSingletonListInverseVariableSupply}, providing
 * single-pass updates and O(1) unassigned element counting.
 */
public class ExternalizedListVariableStateSupply<Solution_> implements
        ListVariableStateSupply<Solution_, Object, Object>,
        SourcedVariableListener<Solution_>,
        ListVariableListener<Solution_, Object, Object> {

    protected final ListVariableDescriptor<Solution_> sourceVariableDescriptor;

    protected Map<Object, Integer> indexMap = null;
    protected Map<Object, Object> inverseEntityMap = null;
    protected int unassignedCount = 0;

    protected ExternalizedIndexVariableProcessor<Solution_> externalizedIndexProcessor = null;
    protected ExternalizedInverseVariableProcessor<Solution_> externalizedInverseProcessor = null;

    protected boolean requiresPositionMap = true;

    public ExternalizedListVariableStateSupply(ListVariableDescriptor<Solution_> sourceVariableDescriptor) {
        this.sourceVariableDescriptor = sourceVariableDescriptor;
    }

    @Override
    public VariableDescriptor<Solution_> getSourceVariableDescriptor() {
        return sourceVariableDescriptor;
    }

    @Override
    public void externalize(IndexShadowVariableDescriptor<Solution_> shadowVariableDescriptor) {
        this.externalizedIndexProcessor = new ExternalizedIndexVariableProcessor<>(
                shadowVariableDescriptor);
        updateRequiresPositionMap();
    }

    @Override
    public void externalize(InverseRelationShadowVariableDescriptor<Solution_> shadowVariableDescriptor) {
        this.externalizedInverseProcessor = new ExternalizedInverseVariableProcessor<>(
                shadowVariableDescriptor,
                sourceVariableDescriptor);
        updateRequiresPositionMap();
    }

    private void updateRequiresPositionMap() {
        boolean newRequiresPositionMap = externalizedIndexProcessor == null || externalizedInverseProcessor == null;
        if (requiresPositionMap && !newRequiresPositionMap) {
            indexMap = null;
            inverseEntityMap = null;
        } else if (!requiresPositionMap && newRequiresPositionMap) {
            indexMap = new IdentityHashMap<>();
            inverseEntityMap = new IdentityHashMap<>();
        }
        requiresPositionMap = newRequiresPositionMap;
    }

    @Override
    public void resetWorkingSolution(ScoreDirector<Solution_> scoreDirector) {
        requiresPositionMap = externalizedIndexProcessor == null || externalizedInverseProcessor == null;
        if (requiresPositionMap) {
            indexMap = new IdentityHashMap<>();
            inverseEntityMap = new IdentityHashMap<>();
        } else {
            indexMap = null;
            inverseEntityMap = null;
        }

        ValueRangeDescriptor<Solution_> valueRangeDescriptor = sourceVariableDescriptor.getValueRangeDescriptor();
        long totalElements;
        if (valueRangeDescriptor.canExtractValueRangeFromSolution()) {
            EntityIndependentValueRangeDescriptor<Solution_> entityIndependentDescriptor =
                    (EntityIndependentValueRangeDescriptor<Solution_>) valueRangeDescriptor;
            CountableValueRange<?> countableValueRange = (CountableValueRange<?>) entityIndependentDescriptor
                    .extractValueRange(scoreDirector.getWorkingSolution());
            totalElements = countableValueRange.getSize();
        } else {
            // Entity-dependent value range: aggregate from all entities
            totalElements = aggregateValueRangeSizeFromEntities(scoreDirector.getWorkingSolution(), valueRangeDescriptor);
        }

        int assignedElements = 0;
        EntityDescriptor<Solution_> entityDescriptor = sourceVariableDescriptor.getEntityDescriptor();
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        for (Object entity : entityDescriptor.extractEntities(scoreDirector.getWorkingSolution())) {
            assignedElements += sourceVariableDescriptor.getListSize(entity);
        }

        unassignedCount = (int) totalElements - assignedElements;

        entityDescriptor.visitAllEntities(scoreDirector.getWorkingSolution(), entity -> {
            List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
            int index = 0;
            for (Object element : listVariable) {
                if (requiresPositionMap) {
                    indexMap.put(element, index);
                    inverseEntityMap.put(element, entity);
                }
                if (externalizedIndexProcessor != null) {
                    externalizedIndexProcessor.addElement(innerScoreDirector, element, index);
                }
                if (externalizedInverseProcessor != null) {
                    externalizedInverseProcessor.addElement(innerScoreDirector, entity, element);
                }
                index++;
            }
        });
    }

    @Override
    public void close() {
        indexMap = null;
        inverseEntityMap = null;
        unassignedCount = 0;
    }

    @Override
    public void beforeEntityAdded(ScoreDirector<Solution_> scoreDirector, Object entity) {
    }

    @Override
    public void afterEntityAdded(ScoreDirector<Solution_> scoreDirector, Object entity) {
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;

        for (int index = 0; index < listVariable.size(); index++) {
            Object element = listVariable.get(index);

            Object oldInverse = requiresPositionMap
                    ? inverseEntityMap.get(element)
                    : (externalizedInverseProcessor != null
                            ? externalizedInverseProcessor.getInverseSingleton(element)
                            : null);

            if (oldInverse == null) {
                unassignedCount--;
            }

            if (requiresPositionMap) {
                indexMap.put(element, index);
                inverseEntityMap.put(element, entity);
            }
            if (externalizedIndexProcessor != null) {
                externalizedIndexProcessor.addElement(innerScoreDirector, element, index);
            }
            if (externalizedInverseProcessor != null) {
                externalizedInverseProcessor.addElement(innerScoreDirector, entity, element);
            }
        }
    }

    @Override
    public void afterListVariableElementUnassigned(ScoreDirector<Solution_> scoreDirector, Object element) {
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        if (requiresPositionMap) {
            inverseEntityMap.remove(element);
            indexMap.remove(element);
        }
        if (externalizedIndexProcessor != null) {
            externalizedIndexProcessor.unassignElement(innerScoreDirector, element);
        }
        if (externalizedInverseProcessor != null) {
            externalizedInverseProcessor.unassignElement(innerScoreDirector, element);
        }
        unassignedCount++;
    }

    @Override
    public void beforeListVariableChanged(ScoreDirector<Solution_> scoreDirector, Object entity, int fromIndex, int toIndex) {
    }

    @Override
    public void afterListVariableChanged(ScoreDirector<Solution_> scoreDirector, Object entity, int fromIndex, int toIndex) {
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;

        for (int index = fromIndex; index < listVariable.size(); index++) {
            Object element = listVariable.get(index);

            if (requiresPositionMap) {
                indexMap.put(element, index);
            }
            if (externalizedIndexProcessor != null) {
                externalizedIndexProcessor.addElement(innerScoreDirector, element, index);
            }

            if (index < toIndex) {
                Object oldInverse = requiresPositionMap
                        ? inverseEntityMap.get(element)
                        : (externalizedInverseProcessor != null
                                ? externalizedInverseProcessor.getInverseSingleton(element)
                                : null);

                if (oldInverse == null) {
                    unassignedCount--;
                }

                if (requiresPositionMap) {
                    inverseEntityMap.put(element, entity);
                }
                if (externalizedInverseProcessor != null) {
                    externalizedInverseProcessor.addElement(innerScoreDirector, entity, element);
                }
            }
        }
    }

    @Override
    public void beforeEntityRemoved(ScoreDirector<Solution_> scoreDirector, Object entity) {
    }

    @Override
    public void afterEntityRemoved(ScoreDirector<Solution_> scoreDirector, Object entity) {
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        InnerScoreDirector<Solution_, ?> innerScoreDirector = (InnerScoreDirector<Solution_, ?>) scoreDirector;
        unassignedCount += listVariable.size();
        retract(innerScoreDirector, entity);
    }

    private void insert(Object entity) {
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        int index = 0;
        for (Object element : listVariable) {
            if (requiresPositionMap) {
                Integer oldIndex = indexMap.put(element, index);
                if (oldIndex != null) {
                    throw new IllegalStateException("The supply (" + this + ") is corrupted,"
                            + " because the element (" + element
                            + ") at index (" + index
                            + ") has an oldIndex (" + oldIndex
                            + ") which is not null.");
                }
                Object oldInverseEntity = inverseEntityMap.put(element, entity);
                if (oldInverseEntity != null) {
                    throw new IllegalStateException("The supply (" + this + ") is corrupted,"
                            + " because the element (" + element
                            + ") has an oldInverseEntity (" + oldInverseEntity
                            + ") which is not null.");
                }
            }
            index++;
        }
    }

    private void retract(InnerScoreDirector<Solution_, ?> scoreDirector, Object entity) {
        List<Object> listVariable = sourceVariableDescriptor.getListVariable(entity);
        int index = 0;
        for (Object element : listVariable) {
            if (requiresPositionMap) {
                Integer oldIndex = indexMap.remove(element);
                if (!Objects.equals(oldIndex, index)) {
                    throw new IllegalStateException("The supply (" + this + ") is corrupted,"
                            + " because the element (" + element
                            + ") at index (" + index
                            + ") has an oldIndex (" + oldIndex
                            + ") which is unexpected.");
                }
                inverseEntityMap.remove(element);
            }
            if (externalizedIndexProcessor != null) {
                externalizedIndexProcessor.unassignElement(scoreDirector, element);
            }
            if (externalizedInverseProcessor != null) {
                externalizedInverseProcessor.unassignElement(scoreDirector, element);
            }
            index++;
        }
    }

    @Override
    public Integer getIndex(Object element) {
        if (requiresPositionMap) {
            return indexMap.get(element);
        } else if (externalizedIndexProcessor != null) {
            return externalizedIndexProcessor.getIndex(element);
        }
        return null;
    }

    @Override
    public Object getInverseSingleton(Object element) {
        if (requiresPositionMap) {
            return inverseEntityMap.get(element);
        } else if (externalizedInverseProcessor != null) {
            return externalizedInverseProcessor.getInverseSingleton(element);
        }
        return null;
    }

    @Override
    public int getUnassignedCount() {
        return unassignedCount;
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
        Object entity = getInverseSingleton(element);
        if (entity == null) {
            return ElementPosition.unassigned();
        }
        Integer index = getIndex(element);
        if (index == null) {
            return ElementPosition.unassigned();
        }
        return ElementPosition.of(entity, index);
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

    private long aggregateValueRangeSizeFromEntities(Solution_ solution,
            ValueRangeDescriptor<Solution_> valueRangeDescriptor) {
        long total = 0;
        EntityDescriptor<Solution_> entityDescriptor = sourceVariableDescriptor.getEntityDescriptor();
        for (Object entity : entityDescriptor.extractEntities(solution)) {
            CountableValueRange<?> valueRange = (CountableValueRange<?>) valueRangeDescriptor
                    .extractValueRange(solution, entity);
            total += valueRange.getSize();
        }
        return total;
    }
}
