package org.optaplanner.core.impl.heuristic.selector.move.generic.list.kopt;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.apache.commons.math3.util.CombinatoricsUtils;
import org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor;
import org.optaplanner.core.impl.domain.variable.list.ElementPosition;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateDemand;
import org.optaplanner.core.impl.domain.variable.list.ListVariableStateSupply;
import org.optaplanner.core.impl.heuristic.move.Move;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionFilter;
import org.optaplanner.core.impl.heuristic.selector.move.generic.GenericMoveSelector;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.heuristic.selector.value.decorator.FilteringValueSelector;
import org.optaplanner.core.impl.solver.scope.SolverScope;

final class KOptListMoveSelector<Solution_> extends GenericMoveSelector<Solution_> {

    private final ListVariableDescriptor<Solution_> listVariableDescriptor;

    private final EntityIndependentValueSelector<Solution_> originSelector;
    private final EntityIndependentValueSelector<Solution_> valueSelector;
    private final int minK;
    private final int maxK;

    private final int[] pickedKDistribution;

    private EntityIndependentValueSelector<Solution_> effectiveOriginSelector;
    private EntityIndependentValueSelector<Solution_> effectiveValueSelector;
    private ListVariableStateSupply<Solution_, Object, Object> listVariableStateSupply;

    public KOptListMoveSelector(
            ListVariableDescriptor<Solution_> listVariableDescriptor,
            EntityIndependentValueSelector<Solution_> originSelector,
            EntityIndependentValueSelector<Solution_> valueSelector,
            int minK,
            int maxK,
            int[] pickedKDistribution) {
        this.listVariableDescriptor = listVariableDescriptor;
        this.originSelector = originSelector;
        this.valueSelector = valueSelector;
        this.minK = minK;
        this.maxK = maxK;
        this.pickedKDistribution = pickedKDistribution;
        this.effectiveOriginSelector = createEffectiveValueSelector(originSelector, this::getListVariableStateSupply);
        this.effectiveValueSelector = createEffectiveValueSelector(valueSelector, this::getListVariableStateSupply);
        phaseLifecycleSupport.addEventListener(effectiveOriginSelector);
        phaseLifecycleSupport.addEventListener(effectiveValueSelector);
    }

    private EntityIndependentValueSelector<Solution_> createEffectiveValueSelector(
            EntityIndependentValueSelector<Solution_> entityIndependentValueSelector,
            Supplier<ListVariableStateSupply<Solution_, Object, Object>> listVariableStateSupplySupplier) {
        List<SelectionFilter<Solution_, Object>> filterList = new ArrayList<>();
        if (listVariableDescriptor.supportsPinning()) {
            filterList.add((scoreDirector, value) -> {
                var elementPosition = listVariableStateSupplySupplier.get().getElementPosition(value);
                if (elementPosition instanceof ElementPosition.UnassignedElement) {
                    return true;
                }
                var positionInList = (ElementPosition.PositionInList) elementPosition;
                return !listVariableDescriptor.isElementPinned(scoreDirector, positionInList.entity(), positionInList.index());
            });
        }
        if (listVariableDescriptor.allowsUnassignedValues()) {
            filterList.add((scoreDirector, value) -> {
                var listVariableStateSupply = listVariableStateSupplySupplier.get();
                if (listVariableStateSupply.getUnassignedCount() == 0) {
                    return true;
                }
                return listVariableStateSupply.isAssigned(value);
            });
        }
        if (filterList.isEmpty()) {
            return entityIndependentValueSelector;
        }
        return (EntityIndependentValueSelector<Solution_>) FilteringValueSelector.create(
                entityIndependentValueSelector, filterList);
    }

    private ListVariableStateSupply<Solution_, Object, Object> getListVariableStateSupply() {
        return Objects.requireNonNull(listVariableStateSupply,
                "Impossible state: The listVariableStateSupply is not initialized yet.");
    }

    @Override
    public void solvingStarted(SolverScope<Solution_> solverScope) {
        super.solvingStarted(solverScope);
        listVariableStateSupply = (ListVariableStateSupply<Solution_, Object, Object>) solverScope.getScoreDirector()
                .getSupplyManager().demand(new ListVariableStateDemand<>(listVariableDescriptor));
    }

    @Override
    public void solvingEnded(SolverScope<Solution_> solverScope) {
        super.solvingEnded(solverScope);
        listVariableStateSupply = null;
    }

    @Override
    public long getSize() {
        long total = 0;
        long valueSelectorSize = effectiveValueSelector.getSize();
        for (int i = minK; i < Math.min(valueSelectorSize, maxK); i++) {
            if (valueSelectorSize > i) { // need more than k nodes in order to perform a k-opt
                long kOptMoveTypes = KOptUtils.getPureKOptMoveTypes(i);

                // A tour with n nodes have n - 1 edges
                // And we chose k of them to remove in a k-opt
                final long edgeChoices;
                if (valueSelectorSize <= Integer.MAX_VALUE) {
                    edgeChoices = CombinatoricsUtils.binomialCoefficient((int) (valueSelectorSize - 1), i);
                } else {
                    edgeChoices = Long.MAX_VALUE;
                }
                total += kOptMoveTypes * edgeChoices;
            }
        }
        return total;
    }

    @Override
    public Iterator<Move<Solution_>> iterator() {
        return new KOptListMoveIterator<>(workingRandom, listVariableDescriptor, listVariableStateSupply,
                effectiveOriginSelector, effectiveValueSelector, minK, maxK, pickedKDistribution);
    }

    @Override
    public boolean isCountable() {
        return false;
    }

    @Override
    public boolean isNeverEnding() {
        return true;
    }
}
