package org.optaplanner.core.impl.solver.termination;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Offset.offset;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.optaplanner.core.api.score.buildin.bendable.BendableScore;
import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;
import org.optaplanner.core.impl.phase.scope.AbstractPhaseScope;
import org.optaplanner.core.impl.score.buildin.HardSoftScoreDefinition;
import org.optaplanner.core.impl.score.definition.ScoreDefinition;
import org.optaplanner.core.impl.score.director.InnerScore;
import org.optaplanner.core.impl.solver.scope.SolverScope;
import org.optaplanner.core.impl.testdata.domain.TestdataSolution;

class BestScoreFeasibleTerminationTest {

    @Test
    void solveTermination() {
        ScoreDefinition scoreDefinition = mock(ScoreDefinition.class);
        when(scoreDefinition.getFeasibleLevelsSize()).thenReturn(1);
        Termination<TestdataSolution> termination = new BestScoreFeasibleTermination<>(scoreDefinition, new double[] {});
        SolverScope<TestdataSolution> solverScope = mock(SolverScope.class);
        when(solverScope.getScoreDefinition()).thenReturn(new HardSoftScoreDefinition());
        when(solverScope.getStartingInitializedScore()).thenReturn(HardSoftScore.of(-100, -100));
        when(solverScope.isBestSolutionInitialized()).thenReturn(true);

        HardSoftScore s1 = HardSoftScore.of(-100, -100);
        doReturn(s1).when(solverScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s1)).when(solverScope).getBestInnerScore();
        assertThat(termination.isSolverTerminated(solverScope)).isFalse();
        assertThat(termination.calculateSolverTimeGradient(solverScope)).isEqualTo(0.0, offset(0.0));

        HardSoftScore s2 = HardSoftScore.of(-80, -100);
        doReturn(s2).when(solverScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s2)).when(solverScope).getBestInnerScore();
        assertThat(termination.isSolverTerminated(solverScope)).isFalse();
        assertThat(termination.calculateSolverTimeGradient(solverScope)).isEqualTo(0.2, offset(0.0));

        HardSoftScore s3 = HardSoftScore.of(-60, -100);
        doReturn(s3).when(solverScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s3)).when(solverScope).getBestInnerScore();
        assertThat(termination.isSolverTerminated(solverScope)).isFalse();
        assertThat(termination.calculateSolverTimeGradient(solverScope)).isEqualTo(0.4, offset(0.0));

        HardSoftScore s4 = HardSoftScore.of(-40, -100);
        doReturn(s4).when(solverScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s4)).when(solverScope).getBestInnerScore();
        assertThat(termination.isSolverTerminated(solverScope)).isFalse();
        assertThat(termination.calculateSolverTimeGradient(solverScope)).isEqualTo(0.6, offset(0.0));

        HardSoftScore s5 = HardSoftScore.of(-20, -100);
        doReturn(s5).when(solverScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s5)).when(solverScope).getBestInnerScore();
        assertThat(termination.isSolverTerminated(solverScope)).isFalse();
        assertThat(termination.calculateSolverTimeGradient(solverScope)).isEqualTo(0.8, offset(0.0));

        HardSoftScore s6 = HardSoftScore.ofSoft(-100);
        doReturn(s6).when(solverScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s6)).when(solverScope).getBestInnerScore();
        assertThat(termination.isSolverTerminated(solverScope)).isTrue();
        assertThat(termination.calculateSolverTimeGradient(solverScope)).isEqualTo(1.0, offset(0.0));
    }

    @Test
    void phaseTermination() {
        ScoreDefinition scoreDefinition = mock(ScoreDefinition.class);
        when(scoreDefinition.getFeasibleLevelsSize()).thenReturn(1);
        Termination<TestdataSolution> termination = new BestScoreFeasibleTermination<>(scoreDefinition, new double[] {});
        AbstractPhaseScope<TestdataSolution> phaseScope = mock(AbstractPhaseScope.class);
        doReturn(HardSoftScore.of(-100, -100)).when(phaseScope).getStartingScore();
        when(phaseScope.isBestSolutionInitialized()).thenReturn(true);

        HardSoftScore s1 = HardSoftScore.of(-100, -100);
        doReturn(s1).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s1)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isFalse();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(0.0, offset(0.0));

        HardSoftScore s2 = HardSoftScore.of(-80, -100);
        doReturn(s2).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s2)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isFalse();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(0.2, offset(0.0));

        HardSoftScore s3 = HardSoftScore.of(-60, -100);
        doReturn(s3).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s3)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isFalse();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(0.4, offset(0.0));

        HardSoftScore s4 = HardSoftScore.of(-40, -100);
        doReturn(s4).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s4)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isFalse();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(0.6, offset(0.0));

        HardSoftScore s5 = HardSoftScore.of(-20, -100);
        doReturn(s5).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s5)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isFalse();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(0.8, offset(0.0));

        HardSoftScore s6 = HardSoftScore.ofSoft(-100);
        doReturn(s6).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(s6)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isTrue();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(1.0, offset(0.0));
    }

    @Test
    void bendablePhaseTermination() {
        ScoreDefinition scoreDefinition = mock(ScoreDefinition.class);
        when(scoreDefinition.getFeasibleLevelsSize()).thenReturn(2);
        Termination<TestdataSolution> termination = new BestScoreFeasibleTermination<>(scoreDefinition, new double[] { 0.0 });
        AbstractPhaseScope<TestdataSolution> phaseScope = mock(AbstractPhaseScope.class);
        doReturn(BendableScore.of(new int[] { -100, -100 }, new int[] { -200, -300 })).when(phaseScope).getStartingScore();
        when(phaseScope.isBestSolutionInitialized()).thenReturn(true);

        BendableScore b1 = BendableScore.of(new int[] { -100, -100 }, new int[] { -200, -300 });
        doReturn(b1).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(b1)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isFalse();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(0.0, offset(0.0));

        BendableScore b2 = BendableScore.of(new int[] { -50, -50 }, new int[] { -200, -300 });
        doReturn(b2).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(b2)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isFalse();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(0.5, offset(0.0));

        BendableScore b3 = BendableScore.of(new int[] { 0, 0 }, new int[] { 0, 0 });
        doReturn(b3).when(phaseScope).getBestScore();
        doReturn(InnerScore.fullyAssigned(b3)).when(phaseScope).getBestInnerScore();
        assertThat(termination.isPhaseTerminated(phaseScope)).isTrue();
        assertThat(termination.calculatePhaseTimeGradient(phaseScope)).isEqualTo(1.0, offset(0.0));
    }
}
