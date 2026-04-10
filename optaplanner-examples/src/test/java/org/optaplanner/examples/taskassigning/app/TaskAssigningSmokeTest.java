package org.optaplanner.examples.taskassigning.app;

import java.util.stream.Stream;

import org.optaplanner.core.api.score.buildin.bendable.BendableScore;
import org.optaplanner.core.api.score.stream.ConstraintStreamImplType;
import org.optaplanner.examples.common.app.SolverSmokeTest;
import org.optaplanner.examples.taskassigning.domain.TaskAssigningSolution;

class TaskAssigningSmokeTest extends SolverSmokeTest<TaskAssigningSolution, BendableScore> {

    private static final String UNSOLVED_DATA_FILE = "data/taskassigning/unsolved/24tasks-8employees.json";

    @Override
    protected TaskAssigningApp createCommonApp() {
        return new TaskAssigningApp();
    }

    @Override
    protected Stream<TestData<BendableScore>> testData() {
        return Stream.of(
                TestData.of(ConstraintStreamImplType.DROOLS, UNSOLVED_DATA_FILE,
                        BendableScore.of(new int[] { 0 }, new int[] { -1000000000, -1000000000, -1000000000, -1000000000 }),
                        BendableScore.of(new int[] { 0 }, new int[] { -1000000000, -1000000000, -1000000000, -1000000000 })),
                TestData.of(ConstraintStreamImplType.BAVET, UNSOLVED_DATA_FILE,
                        BendableScore.of(new int[] { 0 }, new int[] { -1000000000, -1000000000, -1000000000, -1000000000 }),
                        BendableScore.of(new int[] { 0 }, new int[] { -1000000000, -1000000000, -1000000000, -1000000000 })));
    }
}
