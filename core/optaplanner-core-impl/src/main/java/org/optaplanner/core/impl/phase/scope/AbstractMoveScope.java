package org.optaplanner.core.impl.phase.scope;

import java.util.Random;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.score.Score;
import org.optaplanner.core.impl.heuristic.move.Move;
import org.optaplanner.core.impl.score.director.InnerScore;
import org.optaplanner.core.impl.score.director.InnerScoreDirector;

/**
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public abstract class AbstractMoveScope<Solution_> {

    protected final int moveIndex;
    protected final Move<Solution_> move;

    protected InnerScore<?> innerScore = null;

    public AbstractMoveScope(int moveIndex, Move<Solution_> move) {
        this.moveIndex = moveIndex;
        this.move = move;
    }

    public abstract AbstractStepScope<Solution_> getStepScope();

    public int getMoveIndex() {
        return moveIndex;
    }

    public Move<Solution_> getMove() {
        return move;
    }

    /**
     * Returns the raw {@link Score} for this move.
     * This is a backward-compatible bridge method; internally the solver uses {@link InnerScore}.
     *
     * @return the raw score, or null if not set
     */
    public Score getScore() {
        return innerScore == null ? null : innerScore.raw();
    }

    /**
     * Sets the raw {@link Score} for this move.
     * This is a backward-compatible bridge method that wraps the score in a fully-assigned {@link InnerScore}.
     * For more precise control, use {@link #setInnerScore(InnerScore)}.
     *
     * @param score the raw score
     */
    public void setScore(Score score) {
        this.innerScore = score == null ? null : InnerScore.fullyAssigned(score);
    }

    /**
     * Returns the {@link InnerScore} for this move.
     *
     * @return the inner score, or null if not set
     */
    public InnerScore<?> getInnerScore() {
        return innerScore;
    }

    /**
     * Sets the {@link InnerScore} for this move.
     *
     * @param innerScore the inner score
     */
    public void setInnerScore(InnerScore<?> innerScore) {
        this.innerScore = innerScore;
    }

    // ************************************************************************
    // Calculated methods
    // ************************************************************************

    public int getStepIndex() {
        return getStepScope().getStepIndex();
    }

    public <Score_ extends Score<Score_>> InnerScoreDirector<Solution_, Score_> getScoreDirector() {
        return getStepScope().getScoreDirector();
    }

    public Solution_ getWorkingSolution() {
        return getStepScope().getWorkingSolution();
    }

    public Random getWorkingRandom() {
        return getStepScope().getWorkingRandom();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + getStepScope().getStepIndex() + "/" + moveIndex + ")";
    }

}
