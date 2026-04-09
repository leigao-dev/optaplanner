package org.optaplanner.core.impl.phase.scope;

import java.util.Random;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.score.Score;
import org.optaplanner.core.impl.domain.solution.descriptor.SolutionDescriptor;
import org.optaplanner.core.impl.score.director.InnerScore;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;
import org.optaplanner.core.impl.solver.scope.SolverScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public abstract class AbstractPhaseScope<Solution_> {

    protected final transient Logger logger = LoggerFactory.getLogger(getClass());

    protected final SolverScope<Solution_> solverScope;

    protected Long startingSystemTimeMillis;
    protected Long startingScoreCalculationCount;
    protected InnerScore<?> startingInnerScore;
    protected Long endingSystemTimeMillis;
    protected Long endingScoreCalculationCount;
    protected long childThreadsScoreCalculationCount = 0;

    protected int bestSolutionStepIndex;

    public AbstractPhaseScope(SolverScope<Solution_> solverScope) {
        this.solverScope = solverScope;
    }

    public SolverScope<Solution_> getSolverScope() {
        return solverScope;
    }

    public Long getStartingSystemTimeMillis() {
        return startingSystemTimeMillis;
    }

    /**
     * Returns the raw {@link Score} at the start of this phase.
     * This is a backward-compatible bridge method; internally the solver uses {@link InnerScore}.
     *
     * @return the starting raw score
     */
    public <Score_ extends Score<Score_>> Score_ getStartingScore() {
        return startingInnerScore == null ? null : (Score_) startingInnerScore.raw();
    }

    /**
     * Returns the {@link InnerScore} at the start of this phase.
     *
     * @return the starting inner score
     */
    public InnerScore<?> getStartingInnerScore() {
        return startingInnerScore;
    }

    /**
     * Sets the {@link InnerScore} at the start of this phase.
     *
     * @param startingInnerScore the starting inner score
     */
    public void setStartingInnerScore(InnerScore<?> startingInnerScore) {
        this.startingInnerScore = startingInnerScore;
    }

    public Long getEndingSystemTimeMillis() {
        return endingSystemTimeMillis;
    }

    public int getBestSolutionStepIndex() {
        return bestSolutionStepIndex;
    }

    public void setBestSolutionStepIndex(int bestSolutionStepIndex) {
        this.bestSolutionStepIndex = bestSolutionStepIndex;
    }

    public abstract AbstractStepScope<Solution_> getLastCompletedStepScope();

    // ************************************************************************
    // Calculated methods
    // ************************************************************************

    public void reset() {
        bestSolutionStepIndex = -1;
        // solverScope.getBestInnerScore() is null with an uninitialized score
        startingInnerScore =
                solverScope.getBestInnerScore() == null ? solverScope.calculateScore() : solverScope.getBestInnerScore();
        if (getLastCompletedStepScope().getStepIndex() < 0) {
            getLastCompletedStepScope().setInnerScore(startingInnerScore);
        }
    }

    public void startingNow() {
        startingSystemTimeMillis = System.currentTimeMillis();
        startingScoreCalculationCount = getScoreDirector().getCalculationCount();
    }

    public void endingNow() {
        endingSystemTimeMillis = System.currentTimeMillis();
        endingScoreCalculationCount = getScoreDirector().getCalculationCount();
    }

    public SolutionDescriptor<Solution_> getSolutionDescriptor() {
        return solverScope.getSolutionDescriptor();
    }

    public long calculateSolverTimeMillisSpentUpToNow() {
        return solverScope.calculateTimeMillisSpentUpToNow();
    }

    public long calculatePhaseTimeMillisSpentUpToNow() {
        long now = System.currentTimeMillis();
        return now - startingSystemTimeMillis;
    }

    public long getPhaseTimeMillisSpent() {
        return endingSystemTimeMillis - startingSystemTimeMillis;
    }

    public void addChildThreadsScoreCalculationCount(long addition) {
        solverScope.addChildThreadsScoreCalculationCount(addition);
        childThreadsScoreCalculationCount += addition;
    }

    public long getPhaseScoreCalculationCount() {
        return endingScoreCalculationCount - startingScoreCalculationCount + childThreadsScoreCalculationCount;
    }

    /**
     * @return at least 0, per second
     */
    public long getPhaseScoreCalculationSpeed() {
        long timeMillisSpent = getPhaseTimeMillisSpent();
        // Avoid divide by zero exception on a fast CPU
        return getPhaseScoreCalculationCount() * 1000L / (timeMillisSpent == 0L ? 1L : timeMillisSpent);
    }

    public <Score_ extends Score<Score_>> InnerScoreDirector<Solution_, Score_> getScoreDirector() {
        return solverScope.getScoreDirector();
    }

    public Solution_ getWorkingSolution() {
        return solverScope.getWorkingSolution();
    }

    public int getWorkingEntityCount() {
        return solverScope.getWorkingEntityCount();
    }

    public int getWorkingValueCount() {
        return solverScope.getWorkingValueCount();
    }

    /**
     * Calculates the current {@link InnerScore} of the working solution.
     *
     * @return the current inner score
     */
    public InnerScore<?> calculateScore() {
        return solverScope.calculateScore();
    }

    /**
     * Calculates the current raw {@link Score} of the working solution.
     * This is a backward-compatible bridge method.
     *
     * @return the current raw score
     */
    public <Score_ extends Score<Score_>> Score_ calculateRawScore() {
        return (Score_) solverScope.calculateScore().raw();
    }

    public <Score_ extends Score<Score_>> void assertExpectedWorkingScore(Score_ expectedWorkingScore,
            Object completedAction) {
        InnerScoreDirector<Solution_, Score_> innerScoreDirector = getScoreDirector();
        InnerScore<Score_> innerScore = new InnerScore<>(expectedWorkingScore, 0);
        innerScoreDirector.assertExpectedWorkingScore(innerScore, completedAction);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void assertExpectedWorkingScore(InnerScore innerScore, Object completedAction) {
        var innerScoreDirector = getScoreDirector();
        innerScoreDirector.assertExpectedWorkingScore(innerScore, completedAction);
    }

    public <Score_ extends Score<Score_>> void assertWorkingScoreFromScratch(Score_ workingScore,
            Object completedAction) {
        InnerScoreDirector<Solution_, Score_> innerScoreDirector = getScoreDirector();
        InnerScore<Score_> innerScore = new InnerScore<>(workingScore, 0);
        innerScoreDirector.assertWorkingScoreFromScratch(innerScore, completedAction);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void assertWorkingScoreFromScratch(InnerScore innerScore, Object completedAction) {
        var innerScoreDirector = getScoreDirector();
        innerScoreDirector.assertWorkingScoreFromScratch(innerScore, completedAction);
    }

    public <Score_ extends Score<Score_>> void assertPredictedScoreFromScratch(Score_ workingScore,
            Object completedAction) {
        InnerScoreDirector<Solution_, Score_> innerScoreDirector = getScoreDirector();
        InnerScore<Score_> innerScore = new InnerScore<>(workingScore, 0);
        innerScoreDirector.assertPredictedScoreFromScratch(innerScore, completedAction);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void assertPredictedScoreFromScratch(InnerScore innerScore, Object completedAction) {
        var innerScoreDirector = getScoreDirector();
        innerScoreDirector.assertPredictedScoreFromScratch(innerScore, completedAction);
    }

    public <Score_ extends Score<Score_>> void assertShadowVariablesAreNotStale(Score_ workingScore,
            Object completedAction) {
        InnerScoreDirector<Solution_, Score_> innerScoreDirector = getScoreDirector();
        InnerScore<Score_> innerScore = new InnerScore<>(workingScore, 0);
        innerScoreDirector.assertShadowVariablesAreNotStale(innerScore, completedAction);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void assertShadowVariablesAreNotStale(InnerScore innerScore, Object completedAction) {
        var innerScoreDirector = getScoreDirector();
        innerScoreDirector.assertShadowVariablesAreNotStale(innerScore, completedAction);
    }

    public Random getWorkingRandom() {
        return getSolverScope().getWorkingRandom();
    }

    public boolean isBestSolutionInitialized() {
        return solverScope.isBestSolutionInitialized();
    }

    /**
     * Returns the raw {@link Score} of the best solution found so far.
     * This is a backward-compatible bridge method.
     *
     * @return the best raw score, or null if not set
     */
    @SuppressWarnings("unchecked")
    /**
     * Returns the {@link InnerScore} of the best solution found so far.
     *
     * @return the best inner score, or null if not set
     */
    public InnerScore<?> getBestInnerScore() {
        return solverScope.getBestInnerScore();
    }

    public <Score_ extends Score<Score_>> Score_ getBestScore() {
        InnerScore<?> bestInnerScore = solverScope.getBestInnerScore();
        return bestInnerScore == null ? null : (Score_) bestInnerScore.raw();
    }

    public long getPhaseBestSolutionTimeMillis() {
        long bestSolutionTimeMillis = solverScope.getBestSolutionTimeMillis();
        // If the termination is explicitly phase configured, previous phases must not affect it
        if (bestSolutionTimeMillis < startingSystemTimeMillis) {
            bestSolutionTimeMillis = startingSystemTimeMillis;
        }
        return bestSolutionTimeMillis;
    }

    public int getNextStepIndex() {
        return getLastCompletedStepScope().getStepIndex() + 1;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName(); // TODO add + "(" + phaseIndex + ")"
    }

}
