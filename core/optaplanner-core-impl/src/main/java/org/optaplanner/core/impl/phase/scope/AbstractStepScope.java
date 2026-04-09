package org.optaplanner.core.impl.phase.scope;

import java.util.Random;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.score.Score;
import org.optaplanner.core.impl.score.director.InnerScore;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public abstract class AbstractStepScope<Solution_> {

    protected final int stepIndex;

    protected InnerScore<?> innerScore = null;
    protected boolean bestScoreImproved = false;
    // Stays null if there is no need to clone it
    protected Solution_ clonedSolution = null;

    public AbstractStepScope(int stepIndex) {
        this.stepIndex = stepIndex;
    }

    public abstract AbstractPhaseScope<Solution_> getPhaseScope();

    public int getStepIndex() {
        return stepIndex;
    }

    /**
     * Returns the raw {@link Score} for this step.
     * This is a backward-compatible bridge method; internally the solver uses {@link InnerScore}.
     *
     * @return the raw score, or null if not set
     */
    public Score<?> getScore() {
        return innerScore == null ? null : innerScore.raw();
    }

    /**
     * Sets the raw {@link Score} for this step.
     * This is a backward-compatible bridge method that wraps the score in a fully-assigned {@link InnerScore}.
     * For more precise control, use {@link #setInnerScore(InnerScore)}.
     *
     * @param score the raw score
     */
    @SuppressWarnings("unchecked")
    public void setScore(Score<?> score) {
        this.innerScore = score == null ? null : InnerScore.fullyAssigned((Score) score);
    }

    /**
     * Returns the {@link InnerScore} for this step.
     *
     * @return the inner score, or null if not set
     */
    public InnerScore<?> getInnerScore() {
        return innerScore;
    }

    /**
     * Sets the {@link InnerScore} for this step.
     *
     * @param innerScore the inner score
     */
    public void setInnerScore(InnerScore<?> innerScore) {
        this.innerScore = innerScore;
    }

    public boolean getBestScoreImproved() {
        return bestScoreImproved;
    }

    public void setBestScoreImproved(Boolean bestScoreImproved) {
        this.bestScoreImproved = bestScoreImproved;
    }

    // ************************************************************************
    // Calculated methods
    // ************************************************************************

    public <Score_ extends Score<Score_>> InnerScoreDirector<Solution_, Score_> getScoreDirector() {
        return getPhaseScope().getScoreDirector();
    }

    public Solution_ getWorkingSolution() {
        return getPhaseScope().getWorkingSolution();
    }

    public Random getWorkingRandom() {
        return getPhaseScope().getWorkingRandom();
    }

    public Solution_ createOrGetClonedSolution() {
        if (clonedSolution == null) {
            clonedSolution = getScoreDirector().cloneWorkingSolution();
        }
        return clonedSolution;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + stepIndex + ")";
    }

}
