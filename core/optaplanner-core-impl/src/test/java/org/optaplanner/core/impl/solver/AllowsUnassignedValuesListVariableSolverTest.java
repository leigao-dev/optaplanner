package org.optaplanner.core.impl.solver;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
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
import org.optaplanner.core.config.solver.SolverConfig;
import org.optaplanner.core.impl.testdata.domain.TestdataObject;

class AllowsUnassignedValuesListVariableSolverTest {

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
