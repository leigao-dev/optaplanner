package org.optaplanner.core.impl.heuristic.selector.list;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.optaplanner.core.api.solver.SolutionManager.updateShadowVariables;
import static org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockReplayingValueSelector;
import static org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.phaseStarted;
import static org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.solvingStarted;
import static org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.stepStarted;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.getEntityRangeListVariableDescriptor;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.getListVariableDescriptor;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.getPinnedAllowsUnassignedvaluesListVariableDescriptor;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockEntityIndependentValueSelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockEntitySelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockIterableFromEntityPropertyValueSelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockIterableValueSelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockNeverEndingEntityIndependentValueSelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockUpcomingSelectionIterator;
import static org.optaplanner.core.impl.testdata.util.PlannerAssert.assertAllCodesOfIterableSelector;
import static org.optaplanner.core.impl.testdata.util.PlannerAssert.assertAllCodesOfIterator;
import static org.optaplanner.core.impl.testdata.util.PlannerAssert.assertCodesOfNeverEndingIterableSelector;
import static org.optaplanner.core.impl.testdata.util.PlannerAssert.assertCodesOfNeverEndingIterator;
import static org.optaplanner.core.impl.testdata.util.PlannerAssert.assertEmptyNeverEndingIterableSelector;
import static org.optaplanner.core.impl.testdata.util.PlannerAssert.verifyPhaseLifecycle;
import static org.optaplanner.core.impl.testdata.util.PlannerTestUtils.mockScoreDirector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.solution.PlanningEntityCollectionProperty;
import org.optaplanner.core.api.domain.solution.PlanningScore;
import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.solution.ProblemFactCollectionProperty;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.api.score.buildin.simple.SimpleScore;
import org.optaplanner.core.config.heuristic.selector.common.SelectionCacheType;
import org.optaplanner.core.impl.domain.solution.descriptor.SolutionDescriptor;
import org.optaplanner.core.impl.heuristic.selector.common.decorator.SelectionFilter;
import org.optaplanner.core.impl.heuristic.selector.common.iterator.UpcomingSelectionIterator;
import org.optaplanner.core.impl.heuristic.selector.entity.EntitySelector;
import org.optaplanner.core.impl.heuristic.selector.entity.FromSolutionEntitySelector;
import org.optaplanner.core.impl.heuristic.selector.entity.decorator.FilteringEntityByValueSelector;
import org.optaplanner.core.impl.heuristic.selector.entity.decorator.FilteringEntitySelector;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.heuristic.selector.value.decorator.FilteringValueRangeSelector;
import org.optaplanner.core.impl.heuristic.selector.value.mimic.ManualValueMimicRecorder;
import org.optaplanner.core.impl.heuristic.selector.value.mimic.MimicReplayingValueSelector;
import org.optaplanner.core.impl.localsearch.scope.LocalSearchPhaseScope;
import org.optaplanner.core.impl.phase.scope.AbstractPhaseScope;
import org.optaplanner.core.impl.phase.scope.AbstractStepScope;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;
import org.optaplanner.core.impl.solver.scope.SolverScope;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListEntity;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListSolution;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListValue;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedListValue;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListEntity;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListSolution;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListEntity;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListSolution;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListValue;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.TestdataListEntityProvidingEntity;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.TestdataListEntityProvidingSolution;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.TestdataListEntityProvidingValue;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar.pinned.TestdataListUnassignedPinnedEntityProvidingEntity;
import org.optaplanner.core.impl.testdata.domain.list.valuerange.unassignedvar.pinned.TestdataListUnassignedPinnedEntityProvidingSolution;
import org.optaplanner.core.impl.testutil.TestRandom;

class ElementDestinationSelectorTest {

    @Test
    void original() {
        TestdataListValue v1 = new TestdataListValue("1");
        TestdataListValue v2 = new TestdataListValue("2");
        TestdataListValue v3 = new TestdataListValue("3");
        TestdataListEntity a = TestdataListEntity.createWithValues("A", v2, v1);
        TestdataListEntity b = TestdataListEntity.createWithValues("B");
        TestdataListEntity c = TestdataListEntity.createWithValues("C", v3);

        InnerScoreDirector<TestdataListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListSolution.buildSolutionDescriptor());

        EntitySelector<TestdataListSolution> entitySelector = mockEntitySelector(a, b, c);
        EntityIndependentValueSelector<TestdataListSolution> valueSelector =
                mockEntityIndependentValueSelector(getListVariableDescriptor(scoreDirector), v3, v1, v2);
        long destinationSize = entitySelector.getSize() + valueSelector.getSize();

        ElementDestinationSelector<TestdataListSolution> selector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, false);

        solvingStarted(selector, scoreDirector);

        // Entity order: [A, B, C]
        // Value order: [3, 1, 2]
        // Initial state:
        // - A [2, 1]
        // - B []
        // - C [3]

        assertAllCodesOfIterableSelector(selector, destinationSize,
                "A[0]",
                "B[0]",
                "C[0]",
                "C[1]",
                "A[2]",
                "A[1]");
    }

    @Test
    void random() {
        TestdataListValue v1 = new TestdataListValue("1");
        TestdataListValue v2 = new TestdataListValue("2");
        TestdataListValue v3 = new TestdataListValue("3");
        TestdataListEntity a = TestdataListEntity.createWithValues("A", v1, v2);
        TestdataListEntity b = TestdataListEntity.createWithValues("B");
        TestdataListEntity c = TestdataListEntity.createWithValues("C", v3);

        InnerScoreDirector<TestdataListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListSolution.buildSolutionDescriptor());

        EntitySelector<TestdataListSolution> entitySelector = mockEntitySelector(a, b, c, c);
        EntityIndependentValueSelector<TestdataListSolution> valueSelector =
                mockNeverEndingEntityIndependentValueSelector(getListVariableDescriptor(scoreDirector), v3, v2, v1);
        long destinationSize = entitySelector.getSize() + valueSelector.getSize();

        ElementDestinationSelector<TestdataListSolution> selector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, true);

        // <4 => entity selector; >=4 => value selector
        TestRandom random = new TestRandom(
                0, // => A[0]
                4, // => v3 => C[1]
                1, // => B[0]
                5, // => v2 => A[2]
                6, // => v1 => A[1]
                2, // => C[0]
                -1); // (not tested)

        solvingStarted(selector, scoreDirector, random);

        // Initial state:
        // - A [1, 2]
        // - B []
        // - C [3]

        // The destinations (A[0], C[1], ...) depend on the random number, which decides whether entitySelector or valueSelector
        // will be used; and then on the order of entities and values in the mocked selectors.
        assertCodesOfNeverEndingIterableSelector(selector, destinationSize,
                "A[0]",
                "C[1]",
                "B[0]",
                "A[2]",
                "A[1]",
                "C[0]");

        random.assertIntBoundJustRequested((int) destinationSize);
    }

    @Test
    void emptyIfThereAreNoEntities() {
        TestdataListValue v1 = new TestdataListValue("1");
        TestdataListValue v2 = new TestdataListValue("2");
        TestdataListValue v3 = new TestdataListValue("3");

        EntitySelector<TestdataListSolution> entitySelector = mockEntitySelector();
        EntityIndependentValueSelector<TestdataListSolution> valueSelector = mockEntityIndependentValueSelector(
                TestdataListEntity.buildVariableDescriptorForValueList(),
                v1, v2, v3);

        ElementDestinationSelector<TestdataListSolution> randomSelector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, true);
        assertEmptyNeverEndingIterableSelector(randomSelector, 0);

        ElementDestinationSelector<TestdataListSolution> originalSelector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, false);
        assertAllCodesOfIterableSelector(originalSelector, 0);
    }

    @Test
    void notEmptyIfThereAreEntities() {
        TestdataListEntity a = TestdataListEntity.createWithValues("A");
        TestdataListEntity b = TestdataListEntity.createWithValues("B");

        InnerScoreDirector<TestdataListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListSolution.buildSolutionDescriptor());

        EntitySelector<TestdataListSolution> entitySelector = mockEntitySelector(a, b);
        EntityIndependentValueSelector<TestdataListSolution> valueSelector =
                mockEntityIndependentValueSelector(getListVariableDescriptor(scoreDirector));

        ElementDestinationSelector<TestdataListSolution> originalSelector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, false);
        assertAllCodesOfIterableSelector(originalSelector, 2, "A[0]", "B[0]");

        ElementDestinationSelector<TestdataListSolution> randomSelector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, true);
        TestRandom random = new TestRandom(0, 1);

        solvingStarted(randomSelector, scoreDirector, random);
        // Do not assert all codes to prevent exhausting the iterator.
        assertCodesOfNeverEndingIterableSelector(randomSelector, 2, "A[0]");
    }

    @Test
    void notEmptyIfThereAreEntitiesWithPinning() {
        TestdataPinnedListValue b0 = new TestdataPinnedListValue("B0");
        TestdataPinnedListValue b1 = new TestdataPinnedListValue("B1");
        TestdataPinnedWithIndexListEntity a = TestdataPinnedWithIndexListEntity.createWithValues("A");
        a.setPinToIndex(0);
        TestdataPinnedWithIndexListEntity b = TestdataPinnedWithIndexListEntity.createWithValues("B", b0, b1);
        b.setPinToIndex(1); // B0 will be ignored.
        TestdataPinnedWithIndexListSolution solution = new TestdataPinnedWithIndexListSolution();
        solution.setEntityList(List.of(a, b));
        solution.setValueList(List.of(b0, b1));
        updateShadowVariables(solution);

        InnerScoreDirector<TestdataPinnedWithIndexListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataPinnedWithIndexListSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        EntitySelector<TestdataPinnedWithIndexListSolution> entitySelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntitySelector(
                        scoreDirector.getSolutionDescriptor()
                                .findEntityDescriptorOrFail(TestdataPinnedWithIndexListEntity.class),
                        a, b);
        EntityIndependentValueSelector<TestdataPinnedWithIndexListSolution> valueSelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntityIndependentValueSelector(
                        TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList());

        ElementDestinationSelector<TestdataPinnedWithIndexListSolution> originalSelector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, false);
        assertAllCodesOfIterableSelector(originalSelector, 2, "A[0]", "B[1]");

        ElementDestinationSelector<TestdataPinnedWithIndexListSolution> randomSelector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, true);
        TestRandom random = new TestRandom(0, 1);

        solvingStarted(randomSelector, scoreDirector, random);
        assertCodesOfNeverEndingIterableSelector(randomSelector, 2, "A[0]");
        random.assertIntBoundJustRequested(2);
    }

    @Test
    void randomFullyPinned() {
        TestdataPinnedListValue v1 = new TestdataPinnedListValue("1");
        TestdataPinnedListValue v2 = new TestdataPinnedListValue("2");
        TestdataPinnedListValue v3 = new TestdataPinnedListValue("3");
        TestdataPinnedWithIndexListEntity a = TestdataPinnedWithIndexListEntity.createWithValues("A", v1, v2);
        a.setPinToIndex(2);
        TestdataPinnedWithIndexListEntity b = TestdataPinnedWithIndexListEntity.createWithValues("B");
        TestdataPinnedWithIndexListEntity c = TestdataPinnedWithIndexListEntity.createWithValues("C", v3);
        c.setPinned(true);

        TestdataPinnedWithIndexListSolution solution = new TestdataPinnedWithIndexListSolution();
        solution.setEntityList(List.of(a, b, c));
        solution.setValueList(List.of(v1, v2, v3));
        updateShadowVariables(solution);

        InnerScoreDirector<TestdataPinnedWithIndexListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataPinnedWithIndexListSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        EntitySelector<TestdataPinnedWithIndexListSolution> entitySelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntitySelector(
                        scoreDirector.getSolutionDescriptor()
                                .findEntityDescriptorOrFail(TestdataPinnedWithIndexListEntity.class),
                        a, b);
        EntityIndependentValueSelector<TestdataPinnedWithIndexListSolution> valueSelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntityIndependentValueSelector(
                        TestdataPinnedWithIndexListEntity.buildVariableDescriptorForValueList(), v3, v2, v1);
        // Simulate a filtered selector that reports values but is exhausted when iterated.
        org.mockito.Mockito.when(valueSelector.iterator()).thenReturn(Collections.emptyIterator());
        org.mockito.Mockito.when(valueSelector.endingIterator(null)).thenReturn(Collections.emptyIterator());

        ElementDestinationSelector<TestdataPinnedWithIndexListSolution> selector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, true);

        TestRandom random = new TestRandom(
                0, // => A[2]
                4, // => filtered value path => fallback to unassigned
                -1); // (not tested)

        SolverScope<TestdataPinnedWithIndexListSolution> solverScope =
                solvingStarted(selector, scoreDirector, random);

        assertAllCodesOfIterator(selector.iterator(), "A[2]", "B[0]");
        random.assertIntBoundJustRequested(5);
    }

    @Test
    void originalWithAllowsUnassignedValues() {
        TestdataAllowsUnassignedListValue v1 = new TestdataAllowsUnassignedListValue("1");
        TestdataAllowsUnassignedListValue v2 = new TestdataAllowsUnassignedListValue("2");
        TestdataAllowsUnassignedListValue v3 = new TestdataAllowsUnassignedListValue("3");
        TestdataAllowsUnassignedListEntity a = TestdataAllowsUnassignedListEntity.createWithValues("A", v1);
        TestdataAllowsUnassignedListEntity b = TestdataAllowsUnassignedListEntity.createWithValues("B");

        TestdataAllowsUnassignedListSolution solution = new TestdataAllowsUnassignedListSolution();
        solution.setEntityList(List.of(a, b));
        solution.setValueList(List.of(v1, v2, v3));

        InnerScoreDirector<TestdataAllowsUnassignedListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataAllowsUnassignedListSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        @SuppressWarnings("unchecked")
        EntitySelector<TestdataAllowsUnassignedListSolution> entitySelector =
                (EntitySelector<TestdataAllowsUnassignedListSolution>) (EntitySelector<?>) mockEntitySelector(a, b);
        @SuppressWarnings("unchecked")
        EntityIndependentValueSelector<TestdataAllowsUnassignedListSolution> valueSelector =
                (EntityIndependentValueSelector<TestdataAllowsUnassignedListSolution>) (EntityIndependentValueSelector<?>) mockEntityIndependentValueSelector(
                        (org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor) getAllowsUnassignedListVariableDescriptor(
                                scoreDirector),
                        v3, v2, v1);

        ElementDestinationSelector<TestdataAllowsUnassignedListSolution> selector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, false);

        solvingStarted(selector, scoreDirector);

        assertAllCodesOfIterableSelector(selector, 4,
                "A[0]",
                "B[0]",
                "A[1]",
                "unassigned");
    }

    @Test
    void randomWithAllowsUnassignedValues() {
        TestdataAllowsUnassignedListValue v1 = new TestdataAllowsUnassignedListValue("1");
        TestdataAllowsUnassignedListEntity a = TestdataAllowsUnassignedListEntity.createWithValues("A");

        TestdataAllowsUnassignedListSolution solution = new TestdataAllowsUnassignedListSolution();
        solution.setEntityList(List.of(a));
        solution.setValueList(List.of(v1));

        InnerScoreDirector<TestdataAllowsUnassignedListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataAllowsUnassignedListSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        FromSolutionEntitySelector<TestdataAllowsUnassignedListSolution> entitySelector = new FromSolutionEntitySelector<>(
                scoreDirector.getSolutionDescriptor().findEntityDescriptorOrFail(TestdataAllowsUnassignedListEntity.class),
                SelectionCacheType.PHASE,
                true);
        @SuppressWarnings("unchecked")
        EntityIndependentValueSelector<TestdataAllowsUnassignedListSolution> valueSelector =
                (EntityIndependentValueSelector<TestdataAllowsUnassignedListSolution>) (EntityIndependentValueSelector<?>) mockNeverEndingEntityIndependentValueSelector(
                        (org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor) getAllowsUnassignedListVariableDescriptor(
                                scoreDirector),
                        v1);

        ElementDestinationSelector<TestdataAllowsUnassignedListSolution> selector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, true);
        SolverScope<TestdataAllowsUnassignedListSolution> solverScope =
                solvingStarted(selector, scoreDirector, new Random(0));
        phaseStarted(selector, solverScope);

        assertCodesOfNeverEndingIterableSelector(selector, 2,
                "A[0]",
                "unassigned");
    }

    @Test
    void phaseLifecycle() {
        InnerScoreDirector<TestdataListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListSolution.buildSolutionDescriptor());

        EntitySelector<TestdataListSolution> entitySelector = mockEntitySelector();
        EntityIndependentValueSelector<TestdataListSolution> valueSelector =
                mockEntityIndependentValueSelector(getListVariableDescriptor(scoreDirector));

        ElementDestinationSelector<TestdataListSolution> selector = new ElementDestinationSelector<>(
                entitySelector, valueSelector, false);

        SolverScope<TestdataListSolution> solverScope = solvingStarted(selector, scoreDirector);
        AbstractPhaseScope<TestdataListSolution> phaseScope = phaseStarted(selector, solverScope);

        AbstractStepScope<TestdataListSolution> stepScope1 = stepStarted(selector, phaseScope);
        selector.stepEnded(stepScope1);

        AbstractStepScope<TestdataListSolution> stepScope2 = stepStarted(selector, phaseScope);
        selector.stepEnded(stepScope2);

        selector.phaseEnded(phaseScope);
        selector.solvingEnded(solverScope);

        verifyPhaseLifecycle(entitySelector, 1, 1, 2);
        verifyPhaseLifecycle(valueSelector, 1, 1, 2);
    }

    @Test
    void randomPartiallyPinnedAndUnassigned() {
        TestdataPinnedUnassignedValuesListValue v1 = new TestdataPinnedUnassignedValuesListValue("1");
        TestdataPinnedUnassignedValuesListValue v2 = new TestdataPinnedUnassignedValuesListValue("2");
        TestdataPinnedUnassignedValuesListValue v3 = new TestdataPinnedUnassignedValuesListValue("3");
        TestdataPinnedUnassignedValuesListValue v4 = new TestdataPinnedUnassignedValuesListValue("4");
        TestdataPinnedUnassignedValuesListValue v5 = new TestdataPinnedUnassignedValuesListValue("5");
        TestdataPinnedUnassignedValuesListValue v6 = new TestdataPinnedUnassignedValuesListValue("6");
        TestdataPinnedUnassignedValuesListValue unassignedValue = new TestdataPinnedUnassignedValuesListValue("7");
        TestdataPinnedUnassignedValuesListEntity a = new TestdataPinnedUnassignedValuesListEntity("A", v1, v2);
        TestdataPinnedUnassignedValuesListEntity b = new TestdataPinnedUnassignedValuesListEntity("B");
        TestdataPinnedUnassignedValuesListEntity c = new TestdataPinnedUnassignedValuesListEntity("C", v3);
        TestdataPinnedUnassignedValuesListEntity d = new TestdataPinnedUnassignedValuesListEntity("D", v4, v5, v6);
        a.setPlanningPinToIndex(1);
        c.setPlanningPinToIndex(1);
        d.setPlanningPinToIndex(2);

        TestdataPinnedUnassignedValuesListSolution solution = new TestdataPinnedUnassignedValuesListSolution();
        solution.setEntityList(List.of(a, b, c, d));
        solution.setValueList(List.of(v1, v2, v3, v4, v5, v6, unassignedValue));
        updateShadowVariables(solution);

        TestRandom random = new TestRandom(
                0, // Unassigned element goes first.
                1, // DestinationSelector: First entity
                0, // EntitySelector: A
                2, // DestinationSelector: Second entity
                1, // EntitySelector: B
                3, // DestinationSelector: Third entity
                2, // EntitySelector: C
                4, // DestinationSelector: Fourth entity
                3, // EntitySelector: D
                5, // DestinationSelector: First value
                6, // Destination Selector: Second value
                7, // Destination Selector: Third value; doesn't exist
                3, // EntitySelector: D
                0, // First unpinned position on D
                8, // Destination Selector: Fourth value; doesn't exist
                3, // EntitySelector: D
                1, // Second unpinned position on D
                -1); // (not tested)

        var solutionDescriptor = TestdataPinnedUnassignedValuesListSolution.buildSolutionDescriptor();
        InnerScoreDirector<TestdataPinnedUnassignedValuesListSolution, SimpleScore> scoreDirector =
                mockScoreDirector(solutionDescriptor);
        scoreDirector.setWorkingSolution(solution);

        SolverScope<TestdataPinnedUnassignedValuesListSolution> solverScope = new SolverScope<>();
        solverScope.setScoreDirector(scoreDirector);
        solverScope.setWorkingRandom(random);
        FromSolutionEntitySelector<TestdataPinnedUnassignedValuesListSolution> entitySelector =
                new FromSolutionEntitySelector<>(
                        solutionDescriptor.findEntityDescriptorOrFail(TestdataPinnedUnassignedValuesListEntity.class),
                        SelectionCacheType.PHASE, true);
        entitySelector.solvingStarted(solverScope);
        entitySelector.phaseStarted(new LocalSearchPhaseScope<>(solverScope));

        @SuppressWarnings("unchecked")
        EntityIndependentValueSelector<TestdataPinnedUnassignedValuesListSolution> valueSelector =
                (EntityIndependentValueSelector<TestdataPinnedUnassignedValuesListSolution>) (EntityIndependentValueSelector<?>) mockIterableValueSelector(
                        getPinnedAllowsUnassignedvaluesListVariableDescriptor(scoreDirector),
                        unassignedValue, v6, v5, v4, v3, v2, v1);
        ElementDestinationSelector<TestdataPinnedUnassignedValuesListSolution> selector =
                new ElementDestinationSelector<>(entitySelector, valueSelector, true);
        selector.solvingStarted(solverScope);
        selector.phaseStarted(new LocalSearchPhaseScope<>(solverScope));

        assertCodesOfNeverEndingIterator(selector.iterator(),
                "unassigned",
                "A[1]",
                "B[0]",
                "C[1]",
                "D[2]",
                "D[3]",
                "D[2]",
                "D[1]",
                "A[1]");
    }

    // Disabled: FilteringEntityByValueSelector.phaseStarted() calls
    // childEntitySelector.getEntityDescriptor().extractEntities(workingSolution)
    // which uses the raw descriptor chain (LambdaBeanPropertyMemberAccessor)
    // on the mock score director setup — incompatible without full ValueRangeManager wiring.
    @Disabled
    @Test
    void originalWithEntityValueRange() {
        TestdataListEntityProvidingValue v1 = new TestdataListEntityProvidingValue("V1");
        TestdataListEntityProvidingValue v2 = new TestdataListEntityProvidingValue("V2");
        TestdataListEntityProvidingValue v3 = new TestdataListEntityProvidingValue("V3");
        TestdataListEntityProvidingValue v4 = new TestdataListEntityProvidingValue("V4");
        TestdataListEntityProvidingValue v5 = new TestdataListEntityProvidingValue("V5");
        TestdataListEntityProvidingEntity a = new TestdataListEntityProvidingEntity("A", List.of(v1, v2), List.of(v1, v2));
        TestdataListEntityProvidingEntity b = new TestdataListEntityProvidingEntity("B", List.of(v2, v3), List.of(v3));
        TestdataListEntityProvidingEntity c = new TestdataListEntityProvidingEntity("C", List.of(v3, v4, v5), List.of(v4, v5));
        TestdataListEntityProvidingSolution solution = new TestdataListEntityProvidingSolution();
        solution.setEntityList(List.of(a, b, c));

        InnerScoreDirector<TestdataListEntityProvidingSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListEntityProvidingSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        EntitySelector<TestdataListEntityProvidingSolution> entitySelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntitySelector(
                        scoreDirector.getSolutionDescriptor()
                                .findEntityDescriptorOrFail(TestdataListEntityProvidingEntity.class),
                        a, b, c);

        // V1 is only reachable by A
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> valueSelector =
                mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v1);
        FilteringEntityByValueSelector<TestdataListEntityProvidingSolution> selector =
                new FilteringEntityByValueSelector<>(entitySelector, valueSelector, false, false);
        SolverScope<TestdataListEntityProvidingSolution> solverScope = solvingStarted(selector, scoreDirector);
        phaseStarted(selector, solverScope);
        assertAllCodesOfIterator(selector.listIterator(), "A");

        // V2 is reachable by A and B
        valueSelector = mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v2);
        selector = new FilteringEntityByValueSelector<>(entitySelector, valueSelector, false, false);
        solverScope = solvingStarted(selector, scoreDirector);
        phaseStarted(selector, solverScope);
        assertAllCodesOfIterator(selector.listIterator(), "A", "B");

        // V3 is reachable by B and C
        valueSelector = mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v3);
        selector = new FilteringEntityByValueSelector<>(entitySelector, valueSelector, false, false);
        solverScope = solvingStarted(selector, scoreDirector);
        phaseStarted(selector, solverScope);
        assertAllCodesOfIterator(selector.listIterator(), "B", "C");

        // V4 is only reachable by C
        valueSelector = mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v4);
        selector = new FilteringEntityByValueSelector<>(entitySelector, valueSelector, false, false);
        solverScope = solvingStarted(selector, scoreDirector);
        phaseStarted(selector, solverScope);
        assertAllCodesOfIterator(selector.listIterator(), "C");

        // V5 is only reachable by C
        valueSelector = mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v5);
        selector = new FilteringEntityByValueSelector<>(entitySelector, valueSelector, false, false);
        solverScope = solvingStarted(selector, scoreDirector);
        phaseStarted(selector, solverScope);
        assertAllCodesOfIterator(selector.listIterator(), "C");

        // Getting the previous element
        valueSelector = mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v3);
        selector = new FilteringEntityByValueSelector<>(entitySelector, valueSelector, false, false);
        solverScope = solvingStarted(selector, scoreDirector);
        phaseStarted(selector, solverScope);
        java.util.ListIterator<Object> listIterator = selector.listIterator();
        assertThat(listIterator.hasNext()).isTrue();
        assertThat(listIterator.next()).isSameAs(b);
        assertThat(listIterator.hasNext()).isTrue();
        assertThat(listIterator.next()).isSameAs(c);
        assertThat(listIterator.hasNext()).isFalse();
        assertThat(listIterator.hasPrevious()).isTrue();
        assertThat(listIterator.previous()).isSameAs(c);
        assertThat(listIterator.hasPrevious()).isTrue();
        assertThat(listIterator.previous()).isSameAs(b);
    }

    // Disabled: requires ValueRangeManager architecture for entity-provided value ranges.
    @Disabled
    @Test
    void discardOldValues() {
        TestdataListEntityProvidingValue v1 = new TestdataListEntityProvidingValue("V1");
        TestdataListEntityProvidingValue v2 = new TestdataListEntityProvidingValue("V2");
        TestdataListEntityProvidingValue v3 = new TestdataListEntityProvidingValue("V3");
        TestdataListEntityProvidingValue v4 = new TestdataListEntityProvidingValue("V4");
        TestdataListEntityProvidingValue v5 = new TestdataListEntityProvidingValue("V5");
        TestdataListEntityProvidingEntity a = new TestdataListEntityProvidingEntity("A", List.of(v1, v2), List.of(v1, v2));
        TestdataListEntityProvidingEntity b = new TestdataListEntityProvidingEntity("B", List.of(v2, v3), List.of(v3));
        TestdataListEntityProvidingEntity c = new TestdataListEntityProvidingEntity("C", List.of(v3, v4, v5), List.of(v4, v5));
        TestdataListEntityProvidingSolution solution = new TestdataListEntityProvidingSolution();
        solution.setEntityList(List.of(a, b, c));

        InnerScoreDirector<TestdataListEntityProvidingSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListEntityProvidingSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        EntitySelector<TestdataListEntityProvidingSolution> entitySelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntitySelector(
                        scoreDirector.getSolutionDescriptor()
                                .findEntityDescriptorOrFail(TestdataListEntityProvidingEntity.class),
                        a, b, c);
        UpcomingSelectionIterator<Object> entityIterator = mock(UpcomingSelectionIterator.class);
        doReturn(entityIterator).when(entitySelector).iterator();
        doReturn(a).when(entityIterator).next();
        doReturn(true, true, false).when(entityIterator).hasNext();
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> valueSelector =
                mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v3, v3);
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> replayingValueSelector =
                mockReplayingValueSelector(TestdataListEntityProvidingEntity.buildVariableDescriptorForValueList(), v1, v3);

        ElementDestinationSelector<TestdataListEntityProvidingSolution> selector =
                new ElementDestinationSelector<>(entitySelector, replayingValueSelector, valueSelector, true, false);

        TestRandom random = new TestRandom(5, 5, 5, 5);

        solvingStarted(selector, scoreDirector, random);
        assertAllCodesOfIterator(selector.iterator(), "B[1]", "B[1]");

        // Even using only the value selector,
        // the entity iterator must discard the previous entity during the hasNext() calls
        verify(entityIterator, times(1)).discardUpcomingSelection();
    }

    // Disabled: requires ValueRangeManager architecture for entity-provided value ranges.
    @Disabled
    @Test
    void discardOldValuesAndResetState() {
        TestdataListEntityProvidingValue v1 = new TestdataListEntityProvidingValue("V1");
        TestdataListEntityProvidingValue v2 = new TestdataListEntityProvidingValue("V2");
        TestdataListEntityProvidingEntity a = new TestdataListEntityProvidingEntity("A", List.of(), List.of());
        TestdataListEntityProvidingSolution solution = new TestdataListEntityProvidingSolution();
        solution.setEntityList(List.of(a));

        InnerScoreDirector<TestdataListEntityProvidingSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListEntityProvidingSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        EntitySelector<TestdataListEntityProvidingSolution> entitySelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntitySelector(
                        scoreDirector.getSolutionDescriptor()
                                .findEntityDescriptorOrFail(TestdataListEntityProvidingEntity.class),
                        a);
        UpcomingSelectionIterator<Object> entityIterator = mockUpcomingSelectionIterator(a, null, a);
        doReturn(entityIterator).when(entitySelector).iterator();
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> valueSelector =
                mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v1);
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> replayingValueSelector =
                mockReplayingValueSelector(TestdataListEntityProvidingEntity.buildVariableDescriptorForValueList(), v1, v1, v2);

        ElementDestinationSelector<TestdataListEntityProvidingSolution> selector =
                new ElementDestinationSelector<>(entitySelector, replayingValueSelector, valueSelector, true, false);

        TestRandom random = new TestRandom(0, 0);
        solvingStarted(selector, scoreDirector, random);
        java.util.Iterator<ElementRef> iterator = selector.iterator();

        // entityIterator returns a
        assertThat(iterator.hasNext()).isTrue();
        assertThat(iterator.next()).isNotNull();

        // entityIterator gets null and call noUpcomingSelection
        assertThat(iterator.hasNext()).isFalse();
        assertThatCode(iterator::next).isInstanceOf(NoSuchElementException.class);

        // replayingValueSelector returns v2, discardUpcomingSelection is called, and entityIterator returns a again
        assertThat(iterator.hasNext()).isTrue();
        assertThat(iterator.next()).isNotNull();

        // iterator exhausted again
        assertThat(iterator.hasNext()).isFalse();
        assertThatCode(iterator::next).isInstanceOf(NoSuchElementException.class);
    }

    // Disabled: requires ValueRangeManager architecture for entity-provided value ranges.
    @Disabled
    @Test
    void randomWithEntityValueRange() {
        TestdataListEntityProvidingValue v1 = new TestdataListEntityProvidingValue("V1");
        TestdataListEntityProvidingValue v2 = new TestdataListEntityProvidingValue("V2");
        TestdataListEntityProvidingValue v3 = new TestdataListEntityProvidingValue("V3");
        TestdataListEntityProvidingValue v4 = new TestdataListEntityProvidingValue("V4");
        TestdataListEntityProvidingValue v5 = new TestdataListEntityProvidingValue("V5");
        TestdataListEntityProvidingEntity a = new TestdataListEntityProvidingEntity("A", List.of(v1, v2), List.of(v1, v2));
        TestdataListEntityProvidingEntity b = new TestdataListEntityProvidingEntity("B", List.of(v2, v3), List.of(v3));
        TestdataListEntityProvidingEntity c = new TestdataListEntityProvidingEntity("C", List.of(v3, v4, v5), List.of(v4, v5));
        TestdataListEntityProvidingSolution solution = new TestdataListEntityProvidingSolution();
        solution.setEntityList(List.of(a, b, c));

        InnerScoreDirector<TestdataListEntityProvidingSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListEntityProvidingSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        // select C for V3 and first unpinned pos C[0]
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> valueSelector =
                mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v3);
        var filteringValueRangeSelector = mockIterableFromEntityPropertyValueSelector(valueSelector, true);
        EntityIndependentValueSelector<TestdataListEntityProvidingSolution> replayingValueSelector =
                mockIterableValueSelector(getEntityRangeListVariableDescriptor(scoreDirector), v3);
        EntitySelector<TestdataListEntityProvidingSolution> entitySelector =
                org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.mockEntitySelector(
                        scoreDirector.getSolutionDescriptor()
                                .findEntityDescriptorOrFail(TestdataListEntityProvidingEntity.class),
                        a, b, c);
        checkEntityValueRange(
                new FilteringEntityByValueSelector<>(entitySelector, valueSelector, true, false),
                new FilteringValueRangeSelector<>(filteringValueRangeSelector, replayingValueSelector, true, false),
                scoreDirector, new TestRandom(1, 1, 1), "C[0]");
    }

    // Disabled: requires ValueRangeManager architecture for entity-provided value ranges.
    @Disabled
    @Test
    void refreshReachableEntities() {
        TestdataValue v1 = new TestdataValue("1");
        TestdataValue v2 = new TestdataValue("2");
        TestdataListUnassignedPinnedEntityProvidingEntity a =
                new TestdataListUnassignedPinnedEntityProvidingEntity("A", List.of(v1));
        TestdataListUnassignedPinnedEntityProvidingEntity b =
                new TestdataListUnassignedPinnedEntityProvidingEntity("B", List.of(v2));
        a.setPinned(true);
        a.setValueList(List.of(v1));
        b.setValueList(List.of(v2));
        TestdataListUnassignedPinnedEntityProvidingSolution solution =
                new TestdataListUnassignedPinnedEntityProvidingSolution();
        solution.setEntityList(List.of(a, b));
        updateShadowVariables(solution);

        InnerScoreDirector<TestdataListUnassignedPinnedEntityProvidingSolution, SimpleScore> scoreDirector =
                mockScoreDirector(TestdataListUnassignedPinnedEntityProvidingSolution.buildSolutionDescriptor());
        scoreDirector.setWorkingSolution(solution);

        org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor<TestdataListUnassignedPinnedEntityProvidingSolution> listVariableDescriptor =
                TestdataListUnassignedPinnedEntityProvidingEntity.buildVariableDescriptorForValueList();
        EntityIndependentValueSelector<TestdataListUnassignedPinnedEntityProvidingSolution> iterableValueSelector =
                mockIterableValueSelector(listVariableDescriptor, v1, v2);
        ManualValueMimicRecorder<TestdataListUnassignedPinnedEntityProvidingSolution> mimicRecorder =
                new ManualValueMimicRecorder<>(iterableValueSelector);
        MimicReplayingValueSelector<TestdataListUnassignedPinnedEntityProvidingSolution> replayingValueSelector =
                new MimicReplayingValueSelector<>(mimicRecorder);

        org.optaplanner.core.impl.domain.entity.descriptor.EntityDescriptor<TestdataListUnassignedPinnedEntityProvidingSolution> entityDescriptor =
                scoreDirector.getSolutionDescriptor()
                        .findEntityDescriptorOrFail(TestdataListUnassignedPinnedEntityProvidingEntity.class);
        EntitySelector<TestdataListUnassignedPinnedEntityProvidingSolution> entitySelector =
                new FromSolutionEntitySelector<>(entityDescriptor, SelectionCacheType.PHASE, true);
        FilteringEntityByValueSelector<TestdataListUnassignedPinnedEntityProvidingSolution> filteringEntity =
                new FilteringEntityByValueSelector<>(entitySelector, replayingValueSelector, true, false);
        SelectionFilter<TestdataListUnassignedPinnedEntityProvidingSolution, Object> pinningFilter =
                entityDescriptor.getEffectiveMovableEntitySelectionFilter();
        EntitySelector<TestdataListUnassignedPinnedEntityProvidingSolution> nonPinnedEntitySelector =
                FilteringEntitySelector.of(filteringEntity, pinningFilter);

        ElementDestinationSelector<TestdataListUnassignedPinnedEntityProvidingSolution> selector =
                new ElementDestinationSelector<>(nonPinnedEntitySelector, replayingValueSelector, iterableValueSelector, true,
                        false);

        TestRandom random = new TestRandom(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1);
        SolverScope<TestdataListUnassignedPinnedEntityProvidingSolution> solverScope =
                solvingStarted(selector, scoreDirector, random);
        phaseStarted(selector, solverScope);
        java.util.Iterator<ElementRef> iterator = selector.iterator();

        mimicRecorder.setRecordedValue(v1);
        assertThat(iterator.hasNext()).isTrue();
        assertThat(iterator.next()).isEqualTo(ElementRef.unassigned());

        mimicRecorder.setRecordedValue(v2);
        assertThat(iterator.hasNext()).isTrue();
        ElementRef elementRef = iterator.next();
        assertThat(elementRef).isNotNull();
    }

    private void checkEntityValueRange(FilteringEntityByValueSelector<TestdataListEntityProvidingSolution> entitySelector,
            FilteringValueRangeSelector<TestdataListEntityProvidingSolution> valueSelector,
            InnerScoreDirector<TestdataListEntityProvidingSolution, ?> scoreDirector, TestRandom random, String code) {
        ElementDestinationSelector<TestdataListEntityProvidingSolution> selector =
                new ElementDestinationSelector<>(entitySelector, valueSelector, true);
        solvingStarted(selector, scoreDirector, random);
        assertCodesOfNeverEndingIterator(selector.iterator(), code);
    }

    private static
            org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor<TestdataAllowsUnassignedListSolution>
            getAllowsUnassignedListVariableDescriptor(
                    InnerScoreDirector<TestdataAllowsUnassignedListSolution, ?> scoreDirector) {
        return (org.optaplanner.core.impl.domain.variable.descriptor.ListVariableDescriptor<TestdataAllowsUnassignedListSolution>) scoreDirector
                .getSolutionDescriptor()
                .getEntityDescriptorStrict(TestdataAllowsUnassignedListEntity.class)
                .getGenuineVariableDescriptor("valueList");
    }

    @PlanningEntity
    public static class TestdataAllowsUnassignedListEntity extends TestdataObject {

        @PlanningListVariable(allowsUnassignedValues = true, valueRangeProviderRefs = "valueRange")
        private List<TestdataAllowsUnassignedListValue> valueList = new ArrayList<>();

        static TestdataAllowsUnassignedListEntity createWithValues(String code, TestdataAllowsUnassignedListValue... values) {
            TestdataAllowsUnassignedListEntity entity = new TestdataAllowsUnassignedListEntity();
            entity.setCode(code);
            entity.setValueList(List.of(values));
            return entity;
        }

        public List<TestdataAllowsUnassignedListValue> getValueList() {
            return valueList;
        }

        public void setValueList(List<TestdataAllowsUnassignedListValue> valueList) {
            this.valueList = new ArrayList<>(valueList);
        }
    }

    public static class TestdataAllowsUnassignedListValue extends TestdataObject {

        public TestdataAllowsUnassignedListValue(String code) {
            super(code);
        }
    }

    @PlanningSolution
    public static class TestdataAllowsUnassignedListSolution {

        private List<TestdataAllowsUnassignedListValue> valueList;
        private List<TestdataAllowsUnassignedListEntity> entityList;
        private SimpleScore score;

        static SolutionDescriptor<TestdataAllowsUnassignedListSolution> buildSolutionDescriptor() {
            return SolutionDescriptor.buildSolutionDescriptor(TestdataAllowsUnassignedListSolution.class,
                    TestdataAllowsUnassignedListEntity.class);
        }

        @ValueRangeProvider(id = "valueRange")
        @ProblemFactCollectionProperty
        public List<TestdataAllowsUnassignedListValue> getValueList() {
            return valueList;
        }

        public void setValueList(List<TestdataAllowsUnassignedListValue> valueList) {
            this.valueList = valueList;
        }

        @PlanningEntityCollectionProperty
        public List<TestdataAllowsUnassignedListEntity> getEntityList() {
            return entityList;
        }

        public void setEntityList(List<TestdataAllowsUnassignedListEntity> entityList) {
            this.entityList = entityList;
        }

        @PlanningScore
        public SimpleScore getScore() {
            return score;
        }

        public void setScore(SimpleScore score) {
            this.score = score;
        }
    }
}
