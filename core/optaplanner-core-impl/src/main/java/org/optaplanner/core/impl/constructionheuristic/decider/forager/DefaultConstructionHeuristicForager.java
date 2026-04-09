package org.optaplanner.core.impl.constructionheuristic.decider.forager;

import org.optaplanner.core.api.score.Score;
import org.optaplanner.core.config.constructionheuristic.decider.forager.ConstructionHeuristicPickEarlyType;
import org.optaplanner.core.impl.constructionheuristic.scope.ConstructionHeuristicMoveScope;
import org.optaplanner.core.impl.constructionheuristic.scope.ConstructionHeuristicStepScope;
import org.optaplanner.core.impl.score.director.InnerScore;

public class DefaultConstructionHeuristicForager<Solution_> extends AbstractConstructionHeuristicForager<Solution_> {

    protected final ConstructionHeuristicPickEarlyType pickEarlyType;

    protected long selectedMoveCount;
    protected ConstructionHeuristicMoveScope<Solution_> earlyPickedMoveScope;
    protected ConstructionHeuristicMoveScope<Solution_> maxScoreMoveScope;

    public DefaultConstructionHeuristicForager(ConstructionHeuristicPickEarlyType pickEarlyType) {
        this.pickEarlyType = pickEarlyType;
    }

    // ************************************************************************
    // Worker methods
    // ************************************************************************

    @Override
    public void stepStarted(ConstructionHeuristicStepScope<Solution_> stepScope) {
        super.stepStarted(stepScope);
        selectedMoveCount = 0L;
        earlyPickedMoveScope = null;
        maxScoreMoveScope = null;
    }

    @Override
    public void stepEnded(ConstructionHeuristicStepScope<Solution_> stepScope) {
        super.stepEnded(stepScope);
        earlyPickedMoveScope = null;
        maxScoreMoveScope = null;
    }

    @Override
    public void addMove(ConstructionHeuristicMoveScope<Solution_> moveScope) {
        selectedMoveCount++;
        checkPickEarly(moveScope);
        if (maxScoreMoveScope == null || isBetterScore(moveScope.getInnerScore(), maxScoreMoveScope.getInnerScore())) {
            maxScoreMoveScope = moveScope;
        }
    }

    /**
     * Compares scores using raw score first, with {@code unassignedCount} as a tiebreaker.
     * <p>
     * Raw score comes first because in {@code allowsUnassignedValues} mode, a NoChangeMove
     * with a higher raw score (e.g., 0 when assignment is penalized) should win over
     * an assignment move with a lower raw score (e.g., -1).
     * <p>
     * When raw scores are equal, the move with fewer unassigned values is preferred.
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private boolean isBetterScore(InnerScore<?> newInnerScore, InnerScore<?> existingInnerScore) {
        InnerScore newIS = (InnerScore) newInnerScore;
        InnerScore existingIS = (InnerScore) existingInnerScore;
        // First compare raw scores
        int rawComparison = newIS.raw().compareTo(existingIS.raw());
        if (rawComparison != 0) {
            return rawComparison > 0;
        }
        // Raw scores are equal; prefer fewer unassigned values
        return newIS.unassignedCount() < existingIS.unassignedCount();
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    protected void checkPickEarly(ConstructionHeuristicMoveScope<Solution_> moveScope) {
        switch (pickEarlyType) {
            case NEVER:
                break;
            case FIRST_NON_DETERIORATING_SCORE:
                InnerScore lastStepInnerScore = moveScope.getStepScope().getPhaseScope()
                        .getLastCompletedStepScope().getInnerScore();
                // Compare raw score first; if raw score is >= last step's raw score, pick early.
                // Only when raw scores are equal, check unassignedCount doesn't increase.
                Score moveRawScore = (Score) moveScope.getInnerScore().raw();
                Score lastStepRawScore = (Score) ((InnerScore) lastStepInnerScore).raw();
                int rawComparison = moveRawScore.compareTo(lastStepRawScore);
                if (rawComparison > 0) {
                    earlyPickedMoveScope = moveScope;
                } else if (rawComparison == 0) {
                    int moveUnassigned = ((InnerScore) moveScope.getInnerScore()).unassignedCount();
                    int lastStepUnassigned = ((InnerScore) lastStepInnerScore).unassignedCount();
                    if (moveUnassigned <= lastStepUnassigned) {
                        earlyPickedMoveScope = moveScope;
                    }
                }
                break;
            case FIRST_FEASIBLE_SCORE:
                if (moveScope.getInnerScore().isFullyAssigned()
                        && ((Score) moveScope.getInnerScore().raw()).isFeasible()) {
                    earlyPickedMoveScope = moveScope;
                }
                break;
            case FIRST_FEASIBLE_SCORE_OR_NON_DETERIORATING_HARD:
                InnerScore lastStepInnerScore2 = moveScope.getStepScope().getPhaseScope()
                        .getLastCompletedStepScope().getInnerScore();
                // Only compare hard-level differences when both scores are fully assigned.
                if (moveScope.getInnerScore().isFullyAssigned()
                        && lastStepInnerScore2.isFullyAssigned()) {
                    Score newRawScore2 = (Score) moveScope.getInnerScore().raw();
                    Score lastStepRawScore2 = (Score) ((InnerScore) lastStepInnerScore2).raw();
                    Score hardScoreDifference = newRawScore2.subtract(lastStepRawScore2);
                    if (hardScoreDifference.isFeasible()) {
                        earlyPickedMoveScope = moveScope;
                    }
                }
                break;
            default:
                throw new IllegalStateException("The pickEarlyType (" + pickEarlyType + ") is not implemented.");
        }
    }

    @Override
    public boolean isQuitEarly() {
        return earlyPickedMoveScope != null;
    }

    @Override
    public ConstructionHeuristicMoveScope<Solution_> pickMove(ConstructionHeuristicStepScope<Solution_> stepScope) {
        stepScope.setSelectedMoveCount(selectedMoveCount);
        if (earlyPickedMoveScope != null) {
            return earlyPickedMoveScope;
        } else {
            return maxScoreMoveScope;
        }
    }

}
