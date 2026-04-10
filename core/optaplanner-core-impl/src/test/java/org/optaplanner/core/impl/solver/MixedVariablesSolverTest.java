package org.optaplanner.core.impl.solver;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.optaplanner.core.config.score.director.ScoreDirectorFactoryConfig;
import org.optaplanner.core.config.solver.SolverConfig;
import org.optaplanner.core.config.solver.termination.TerminationConfig;
import org.optaplanner.core.impl.score.DummySimpleScoreEasyScoreCalculator;
import org.optaplanner.core.impl.testdata.domain.TestdataValue;
import org.optaplanner.core.impl.testdata.domain.list.mixed.TestdataMixedVariablesEntity;
import org.optaplanner.core.impl.testdata.domain.list.mixed.TestdataMixedVariablesSolution;

class MixedVariablesSolverTest {

    @Test
    void solveMixedBasicAndListVariablesWithDefaultPhases() {
        SolverConfig solverConfig = new SolverConfig()
                .withSolutionClass(TestdataMixedVariablesSolution.class)
                .withEntityClasses(TestdataMixedVariablesEntity.class)
                .withScoreDirectorFactory(new ScoreDirectorFactoryConfig()
                        .withEasyScoreCalculatorClass(DummySimpleScoreEasyScoreCalculator.class))
                .withTerminationConfig(new TerminationConfig().withScoreCalculationCountLimit(100L));

        TestdataValue v1 = new TestdataValue("v1");
        TestdataValue v2 = new TestdataValue("v2");
        TestdataMixedVariablesEntity entity = new TestdataMixedVariablesEntity("e1", new ArrayList<>(), null);
        TestdataMixedVariablesSolution problem = new TestdataMixedVariablesSolution();
        problem.setValueList(List.of(v1, v2));
        problem.setEntity(entity);

        TestdataMixedVariablesSolution solution = new DefaultSolverFactory<TestdataMixedVariablesSolution>(solverConfig)
                .buildSolver()
                .solve(problem);

        assertThat(solution.getEntity().getValue()).isNotNull();
        assertThat(solution.getEntity().getValueList()).containsExactlyInAnyOrder(v1, v2);
    }

}
