package org.optaplanner.core.impl.heuristic.selector.list;

import static org.optaplanner.core.api.solver.SolutionManager.updateShadowVariables;
import static org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.phaseStarted;
import static org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.solvingStarted;
import static org.optaplanner.core.impl.heuristic.selector.SelectorTestUtils.stepStarted;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.getListVariableDescriptor;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.getPinnedAllowsUnassignedvaluesListVariableDescriptor;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockEntityIndependentValueSelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockEntitySelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockIterableValueSelector;
import static org.optaplanner.core.impl.testdata.domain.list.TestdataListUtils.mockNeverEndingEntityIndependentValueSelector;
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
import org.optaplanner.core.impl.heuristic.selector.entity.EntitySelector;
import org.optaplanner.core.impl.heuristic.selector.entity.FromSolutionEntitySelector;
import org.optaplanner.core.impl.heuristic.selector.value.EntityIndependentValueSelector;
import org.optaplanner.core.impl.localsearch.scope.LocalSearchPhaseScope;
import org.optaplanner.core.impl.phase.scope.AbstractPhaseScope;
import org.optaplanner.core.impl.phase.scope.AbstractStepScope;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;
import org.optaplanner.core.impl.solver.scope.SolverScope;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListEntity;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListSolution;
import org.optaplanner.core.impl.testdata.domain.list.TestdataListValue;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedListValue;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListEntity;
import org.optaplanner.core.impl.testdata.domain.list.pinned.TestdataPinnedWithIndexListSolution;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListEntity;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListSolution;
import org.optaplanner.core.impl.testdata.domain.list.pinned.unassigned.TestdataPinnedUnassignedValuesListValue;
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
                        TestdataPinnedWithIndexListEntity.buildEntityDescriptor(), a, b);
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
                        TestdataPinnedWithIndexListEntity.buildEntityDescriptor(), a, b);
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

    @Test
    @Disabled("OptaPlanner does not have FilteringEntityByValueSelector required by this Timefold test")
    void originalWithEntityValueRange() {
        // This test is migrated from Timefold's ElementDestinationSelectorTest.originalWithEntityValueRange().
        // It cannot be enabled because OptaPlanner does not have FilteringEntityByValueSelector,
        // which is required to filter entities by value reachability in entity-provided value range scenarios.
    }

    @Test
    @Disabled("OptaPlanner ElementDestinationSelector lacks the 5-arg constructor with replayingValueSelector "
            + "required by this Timefold test")
    void discardOldValues() {
        // This test is migrated from Timefold's ElementDestinationSelectorTest.discardOldValues().
        // It cannot be enabled because OptaPlanner's ElementDestinationSelector only has a 3-arg constructor
        // (entitySelector, valueSelector, randomSelection), while this test requires the 5-arg constructor
        // (entitySelector, replayingValueSelector, valueSelector, randomSelection, isExhaustiveSearch).
    }

    @Test
    @Disabled("OptaPlanner ElementDestinationSelector lacks the 5-arg constructor with replayingValueSelector "
            + "required by this Timefold test")
    void discardOldValuesAndResetState() {
        // This test is migrated from Timefold's ElementDestinationSelectorTest.discardOldValuesAndResetState().
        // It cannot be enabled because OptaPlanner's ElementDestinationSelector only has a 3-arg constructor
        // (entitySelector, valueSelector, randomSelection), while this test requires the 5-arg constructor
        // (entitySelector, replayingValueSelector, valueSelector, randomSelection, isExhaustiveSearch).
    }

    @Test
    @Disabled("OptaPlanner lacks FilteringValueRangeSelector, IterableFromEntityPropertyValueSelector, "
            + "and FilteringEntityByValueSelector required by this Timefold test")
    void randomWithEntityValueRange() {
        // This test is migrated from Timefold's ElementDestinationSelectorTest.randomWithEntityValueRange().
        // It cannot be enabled because OptaPlanner does not have:
        // - FilteringValueRangeSelector
        // - IterableFromEntityPropertyValueSelector
        // - FilteringEntityByValueSelector
    }

    @Test
    @Disabled("OptaPlanner ElementDestinationSelector lacks the 5-arg constructor with replayingValueSelector "
            + "and isExhaustiveSearch, and lacks FilteringEntityByValueSelector required by this Timefold test")
    void refreshReachableEntities() {
        // This test is migrated from Timefold's ElementDestinationSelectorTest.refreshReachableEntities().
        // It cannot be enabled because:
        // - OptaPlanner's ElementDestinationSelector only has a 3-arg constructor (entitySelector, valueSelector, randomSelection)
        // - OptaPlanner does not have FilteringEntityByValueSelector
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
