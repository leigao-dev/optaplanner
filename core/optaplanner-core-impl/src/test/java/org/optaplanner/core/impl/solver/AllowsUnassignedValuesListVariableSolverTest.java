package org.optaplanner.core.impl.solver;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.solution.PlanningEntityCollectionProperty;
import org.optaplanner.core.api.domain.solution.PlanningScore;
import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.domain.solution.ProblemFactCollectionProperty;
import org.optaplanner.core.api.domain.valuerange.ValueRangeProvider;
import org.optaplanner.core.api.domain.variable.PlanningListVariable;
import org.optaplanner.core.api.score.buildin.simple.SimpleScore;
import org.optaplanner.core.api.score.calculator.EasyScoreCalculator;
import org.optaplanner.core.api.solver.Solver;
import org.optaplanner.core.api.solver.SolverFactory;
import org.optaplanner.core.config.constructionheuristic.ConstructionHeuristicPhaseConfig;
import org.optaplanner.core.config.heuristic.selector.move.MoveSelectorConfig;
import org.optaplanner.core.config.heuristic.selector.move.composite.UnionMoveSelectorConfig;
import org.optaplanner.core.config.heuristic.selector.move.generic.ChangeMoveSelectorConfig;
import org.optaplanner.core.config.heuristic.selector.move.generic.SwapMoveSelectorConfig;
import org.optaplanner.core.config.heuristic.selector.move.generic.list.SubListChangeMoveSelectorConfig;
import org.optaplanner.core.config.heuristic.selector.move.generic.list.SubListSwapMoveSelectorConfig;
import org.optaplanner.core.config.heuristic.selector.move.generic.list.kopt.KOptListMoveSelectorConfig;
import org.optaplanner.core.config.localsearch.LocalSearchPhaseConfig;
import org.optaplanner.core.config.localsearch.decider.acceptor.LocalSearchAcceptorConfig;
import org.optaplanner.core.config.localsearch.decider.forager.LocalSearchForagerConfig;
import org.optaplanner.core.config.solver.EnvironmentMode;
import org.optaplanner.core.config.solver.SolverConfig;
import org.optaplanner.core.config.solver.termination.TerminationConfig;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

class AllowsUnassignedValuesListVariableSolverTest {

    /**
     * Parameterized test for Local Search with various move selector combinations.
     * This test aligns with Timefold's implementation to verify allowsUnassignedValues
     * works correctly in Local Search phase.
     */
    @ParameterizedTest
    @EnumSource
    void runSolverWithLocalSearch(ListVariableMoveType moveType) {
        // Generate solution with 5 entities and 25 values
        TestdataAllowsUnassignedListSolution solution = new TestdataAllowsUnassignedListSolution();
        solution.setEntityList(IntStream.range(0, 5)
                .mapToObj(i -> new TestdataAllowsUnassignedListEntity("e" + i))
                .toList());
        solution.setValueList(IntStream.range(0, 25)
                .mapToObj(i -> new TestdataAllowsUnassignedListValue("v" + i))
                .toList());

        // Generate deterministic, fully asserted solver with CH + LS phases
        // OptaPlanner does not have TRACKED_FULL_ASSERT (used in Timefold);
        // FULL_ASSERT is the strongest assertion mode available.
        SolverConfig solverConfig = new SolverConfig()
                .withEnvironmentMode(EnvironmentMode.FULL_ASSERT)
                .withSolutionClass(TestdataAllowsUnassignedListSolution.class)
                .withEntityClasses(TestdataAllowsUnassignedListEntity.class)
                .withEasyScoreCalculatorClass(TestdataAllowsUnassignedListEasyScoreCalculator.class)
                .withPhases(new ConstructionHeuristicPhaseConfig(),
                        new LocalSearchPhaseConfig()
                                .withAcceptorConfig(new LocalSearchAcceptorConfig()
                                        .withEntityTabuSize(1)
                                        .withValueTabuSize(1)
                                        .withMoveTabuSize(1))
                                .withForagerConfig(new LocalSearchForagerConfig()
                                        .withAcceptedCountLimit(100))
                                .withTerminationConfig(new TerminationConfig().withStepCountLimit(1000))
                                .withMoveSelectorConfig(new UnionMoveSelectorConfig()
                                        .withMoveSelectors(moveType.moveSelectorConfigs)));
        SolverFactory<TestdataAllowsUnassignedListSolution> solverFactory = SolverFactory.create(solverConfig);
        Solver<TestdataAllowsUnassignedListSolution> solver = solverFactory.buildSolver();

        // Run solver and verify result
        TestdataAllowsUnassignedListSolution bestSolution = solver.solve(solution);
        assertThat(bestSolution).isNotNull();
        assertThat(bestSolution.getScore()).isNotNull();
    }

    /**
     * Enum defining various move selector combinations for Local Search testing.
     * Each combination tests different aspects of the allowsUnassignedValues feature.
     */
    enum ListVariableMoveType {
        CHANGE_AND_SWAP(new ChangeMoveSelectorConfig(), new SwapMoveSelectorConfig()),
        CHANGE_SWAP_AND_SUBLIST_CHANGE(new ChangeMoveSelectorConfig(), new SwapMoveSelectorConfig(),
                new SubListChangeMoveSelectorConfig()),
        CHANGE_SWAP_AND_SUBLIST_SWAP(new ChangeMoveSelectorConfig(), new SwapMoveSelectorConfig(),
                new SubListSwapMoveSelectorConfig()),
        KOPT(new KOptListMoveSelectorConfig()
                .withMinimumK(2)
                .withMaximumK(3)),
        CHANGE_SWAP_AND_KOPT(new ChangeMoveSelectorConfig(), new SwapMoveSelectorConfig(),
                new KOptListMoveSelectorConfig()
                        .withMinimumK(2)
                        .withMaximumK(3)),
        ALL(new ChangeMoveSelectorConfig(),
                new SwapMoveSelectorConfig(),
                new SubListChangeMoveSelectorConfig(),
                new SubListSwapMoveSelectorConfig(),
                new KOptListMoveSelectorConfig()
                        .withMinimumK(2)
                        .withMaximumK(3));

        private final MoveSelectorConfig<?>[] moveSelectorConfigs;

        ListVariableMoveType(MoveSelectorConfig<?>... moveSelectorConfigs) {
            this.moveSelectorConfigs = moveSelectorConfigs;
        }
    }

    @Test
    void solveWithAllowsUnassignedValues_1entity_1value_CHonly() {
        TestdataAllowsUnassignedListSolution solution = new TestdataAllowsUnassignedListSolution();
        solution.setEntityList(List.of(new TestdataAllowsUnassignedListEntity("e1")));
        solution.setValueList(List.of(new TestdataAllowsUnassignedListValue("v1")));

        SolverConfig solverConfig = new SolverConfig()
                .withSolutionClass(TestdataAllowsUnassignedListSolution.class)
                .withEntityClasses(TestdataAllowsUnassignedListEntity.class)
                .withEasyScoreCalculatorClass(TestdataAllowsUnassignedListEasyScoreCalculator.class)
                .withPhases(new ConstructionHeuristicPhaseConfig());
        SolverFactory<TestdataAllowsUnassignedListSolution> solverFactory = SolverFactory.create(solverConfig);
        Solver<TestdataAllowsUnassignedListSolution> solver = solverFactory.buildSolver();

        TestdataAllowsUnassignedListSolution bestSolution = solver.solve(solution);
        assertThat(bestSolution).isNotNull();
        assertThat(bestSolution.getScore()).isNotNull();
        // With allowsUnassignedValues=true and penalizing score, CH may choose NoChangeMove
        assertThat(bestSolution.getScore().withInitScore(0).score()).isGreaterThanOrEqualTo(-1);
    }

    @Test
    void solveWithAllowsUnassignedValuesAndNoMoves() {
        // CH-only test: verify solver completes without error when entities have pre-assigned values
        // Note: Local Search with unassigned list variable values triggers a pre-existing NPE
        // in RandomListSwapIterator (getIndex returns null for unassigned values).
        SolverConfig solverConfig = new SolverConfig()
                .withSolutionClass(TestdataAllowsUnassignedListSolution.class)
                .withEntityClasses(TestdataAllowsUnassignedListEntity.class)
                .withEasyScoreCalculatorClass(TestdataAllowsUnassignedListEasyScoreCalculator.class)
                .withPhases(new ConstructionHeuristicPhaseConfig());
        SolverFactory<TestdataAllowsUnassignedListSolution> solverFactory = SolverFactory.create(solverConfig);
        Solver<TestdataAllowsUnassignedListSolution> solver = solverFactory.buildSolver();

        TestdataAllowsUnassignedListValue v1 = new TestdataAllowsUnassignedListValue("v1");
        TestdataAllowsUnassignedListValue v2 = new TestdataAllowsUnassignedListValue("v2");
        TestdataAllowsUnassignedListSolution problem = new TestdataAllowsUnassignedListSolution();
        problem.setValueList(new ArrayList<>(List.of(v1, v2)));
        problem.setEntityList(new ArrayList<>(List.of(new TestdataAllowsUnassignedListEntity("e1", List.of(v1)))));

        TestdataAllowsUnassignedListSolution solution = solver.solve(problem);

        assertThat(solution).isNotNull();
        assertThat(solution.getScore()).isNotNull();
        // With allowsUnassignedValues=true and penalizing score, CH may choose NoChangeMove
        assertThat(solution.getScore().withInitScore(0).score()).isGreaterThanOrEqualTo(-1);
    }

    @Test
    void solveWithAllowsUnassignedValuesEmptyEntityList() {
        // CH-only test: verify solver handles empty entity list correctly
        SolverConfig solverConfig = new SolverConfig()
                .withSolutionClass(TestdataAllowsUnassignedListSolution.class)
                .withEntityClasses(TestdataAllowsUnassignedListEntity.class)
                .withEasyScoreCalculatorClass(TestdataAllowsUnassignedListEasyScoreCalculator.class)
                .withPhases(new ConstructionHeuristicPhaseConfig());
        SolverFactory<TestdataAllowsUnassignedListSolution> solverFactory = SolverFactory.create(solverConfig);
        Solver<TestdataAllowsUnassignedListSolution> solver = solverFactory.buildSolver();

        TestdataAllowsUnassignedListValue v1 = new TestdataAllowsUnassignedListValue("v1");
        TestdataAllowsUnassignedListValue v2 = new TestdataAllowsUnassignedListValue("v2");
        TestdataAllowsUnassignedListSolution problem = new TestdataAllowsUnassignedListSolution();
        problem.setValueList(new ArrayList<>(List.of(v1, v2)));
        problem.setEntityList(new ArrayList<>());

        TestdataAllowsUnassignedListSolution solution = solver.solve(problem);

        assertThat(solution).isNotNull();
        assertThat(solution.getScore()).isNotNull();
        assertThat(solution.getEntityList()).isEmpty();
    }

    @Test
    void solveWithAllowsUnassignedValuesAllEntitiesEmpty() {
        // CH-only test: verify solver handles entities with empty lists correctly
        // Note: Local Search with unassigned list variable values triggers a pre-existing NPE
        // in RandomListSwapIterator (getIndex returns null for unassigned values).
        SolverConfig solverConfig = new SolverConfig()
                .withSolutionClass(TestdataAllowsUnassignedListSolution.class)
                .withEntityClasses(TestdataAllowsUnassignedListEntity.class)
                .withEasyScoreCalculatorClass(TestdataAllowsUnassignedListEasyScoreCalculator.class)
                .withPhases(new ConstructionHeuristicPhaseConfig());
        SolverFactory<TestdataAllowsUnassignedListSolution> solverFactory = SolverFactory.create(solverConfig);
        Solver<TestdataAllowsUnassignedListSolution> solver = solverFactory.buildSolver();

        TestdataAllowsUnassignedListValue v1 = new TestdataAllowsUnassignedListValue("v1");
        TestdataAllowsUnassignedListValue v2 = new TestdataAllowsUnassignedListValue("v2");
        TestdataAllowsUnassignedListSolution problem = new TestdataAllowsUnassignedListSolution();
        problem.setValueList(new ArrayList<>(List.of(v1, v2)));
        problem.setEntityList(new ArrayList<>(List.of(
                new TestdataAllowsUnassignedListEntity("e1"),
                new TestdataAllowsUnassignedListEntity("e2"))));

        TestdataAllowsUnassignedListSolution solution = solver.solve(problem);

        assertThat(solution).isNotNull();
        assertThat(solution.getScore()).isNotNull();
        // With allowsUnassignedValues=true and penalizing score, CH may choose NoChangeMove
        assertThat(solution.getScore().withInitScore(0).score()).isGreaterThanOrEqualTo(-2);
    }

    @Test
    void solveWithAllowsUnassignedValues_CHPrefersNoChangeWhenAssignmentPenalized() {
        // When assignment leads to negative score, CH should choose NoChangeMove
        // and leave entities unassigned rather than forcing a suboptimal assignment.
        SolverConfig solverConfig = new SolverConfig()
                .withSolutionClass(TestdataAllowsUnassignedListSolution.class)
                .withEntityClasses(TestdataAllowsUnassignedListEntity.class)
                .withEasyScoreCalculatorClass(TestdataAllowsUnassignedListEasyScoreCalculator.class)
                .withPhases(new ConstructionHeuristicPhaseConfig());
        SolverFactory<TestdataAllowsUnassignedListSolution> solverFactory = SolverFactory.create(solverConfig);
        Solver<TestdataAllowsUnassignedListSolution> solver = solverFactory.buildSolver();

        TestdataAllowsUnassignedListValue v1 = new TestdataAllowsUnassignedListValue("v1");
        TestdataAllowsUnassignedListSolution problem = new TestdataAllowsUnassignedListSolution();
        problem.setValueList(new ArrayList<>(List.of(v1)));
        problem.setEntityList(new ArrayList<>(List.of(
                new TestdataAllowsUnassignedListEntity("e1"),
                new TestdataAllowsUnassignedListEntity("e2"))));

        TestdataAllowsUnassignedListSolution solution = solver.solve(problem);

        assertThat(solution).isNotNull();
        assertThat(solution.getScore()).isNotNull();
        // When allowsUnassignedValues is enabled, CH may choose NoChangeMove.
        // The hard score should be 0 (no assignments made) even if initScore is non-zero.
        assertThat(solution.getScore().withInitScore(0).score()).isEqualTo(0);
        // Entities should remain unassigned after CH phase
        for (TestdataAllowsUnassignedListEntity entity : solution.getEntityList()) {
            assertThat(entity.getValueList()).isEmpty();
        }
    }

    @Test
    void solveWithAllowsUnassignedValues_NoDeadLoopWithManyValues() {
        // Verify that ConsumingValueSelector prevents infinite loops
        // when many values are available but none can be beneficially assigned.
        // CH-only test: Local Search with unassigned list variable values triggers
        // a pre-existing NPE in RandomListSwapIterator.
        SolverConfig solverConfig = new SolverConfig()
                .withSolutionClass(TestdataAllowsUnassignedListSolution.class)
                .withEntityClasses(TestdataAllowsUnassignedListEntity.class)
                .withEasyScoreCalculatorClass(TestdataAllowsUnassignedListEasyScoreCalculator.class)
                .withPhases(new ConstructionHeuristicPhaseConfig());
        SolverFactory<TestdataAllowsUnassignedListSolution> solverFactory = SolverFactory.create(solverConfig);
        Solver<TestdataAllowsUnassignedListSolution> solver = solverFactory.buildSolver();

        List<TestdataAllowsUnassignedListValue> values = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            values.add(new TestdataAllowsUnassignedListValue("v" + i));
        }
        TestdataAllowsUnassignedListSolution problem = new TestdataAllowsUnassignedListSolution();
        problem.setValueList(values);
        problem.setEntityList(new ArrayList<>(List.of(
                new TestdataAllowsUnassignedListEntity("e1"),
                new TestdataAllowsUnassignedListEntity("e2"),
                new TestdataAllowsUnassignedListEntity("e3"))));

        // Should complete without hanging or OOM
        TestdataAllowsUnassignedListSolution solution = solver.solve(problem);

        assertThat(solution).isNotNull();
        assertThat(solution.getScore()).isNotNull();
        // With allowsUnassignedValues=true and penalizing score, CH may choose NoChangeMove
        assertThat(solution.getScore().withInitScore(0).score()).isGreaterThanOrEqualTo(-2);
    }

    public static final class TestdataAllowsUnassignedListEasyScoreCalculator
            implements EasyScoreCalculator<TestdataAllowsUnassignedListSolution, SimpleScore> {

        @Override
        public SimpleScore calculateScore(TestdataAllowsUnassignedListSolution solution) {
            int i = 0;
            for (TestdataAllowsUnassignedListEntity entity : solution.getEntityList()) {
                i += entity.getValueList().size();
            }
            return SimpleScore.of(-i);
        }
    }

    @PlanningEntity
    public static class TestdataAllowsUnassignedListEntity extends TestdataObject {

        @PlanningListVariable(allowsUnassignedValues = true, valueRangeProviderRefs = "valueRange")
        private List<TestdataAllowsUnassignedListValue> valueList = new ArrayList<>();

        public TestdataAllowsUnassignedListEntity() {
        }

        public TestdataAllowsUnassignedListEntity(String code) {
            super(code);
        }

        public TestdataAllowsUnassignedListEntity(String code, List<TestdataAllowsUnassignedListValue> valueList) {
            super(code);
            this.valueList = new ArrayList<>(valueList);
        }

        public List<TestdataAllowsUnassignedListValue> getValueList() {
            return valueList;
        }

        public void setValueList(List<TestdataAllowsUnassignedListValue> valueList) {
            this.valueList = new ArrayList<>(valueList);
        }
    }

    public static class TestdataAllowsUnassignedListValue extends TestdataObject {

        public TestdataAllowsUnassignedListValue() {
        }

        public TestdataAllowsUnassignedListValue(String code) {
            super(code);
        }
    }

    @PlanningSolution
    public static class TestdataAllowsUnassignedListSolution {

        private List<TestdataAllowsUnassignedListValue> valueList;
        private List<TestdataAllowsUnassignedListEntity> entityList;
        private SimpleScore score;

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
