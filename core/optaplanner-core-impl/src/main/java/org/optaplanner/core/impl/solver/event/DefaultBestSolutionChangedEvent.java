package org.optaplanner.core.impl.solver.event;

import org.optaplanner.core.api.score.Score;
import org.optaplanner.core.api.solver.Solver;
import org.optaplanner.core.api.solver.event.BestSolutionChangedEvent;
import org.optaplanner.core.impl.score.director.InnerScore;

/**
 * Default implementation of {@link BestSolutionChangedEvent}.
 *
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public final class DefaultBestSolutionChangedEvent<Solution_> implements BestSolutionChangedEvent<Solution_> {

    private final Solver<Solution_> solver;
    private final long timeMillisSpent;
    private final Solution_ newBestSolution;
    private final Score<?> newBestScore;
    private final boolean isNewBestSolutionInitialized;
    private final int unassignedCount;

    public DefaultBestSolutionChangedEvent(Solver<Solution_> solver, long timeMillisSpent,
            Solution_ newBestSolution, InnerScore<?> innerScore) {
        this.solver = solver;
        this.timeMillisSpent = timeMillisSpent;
        this.newBestSolution = newBestSolution;
        this.newBestScore = innerScore.raw();
        this.isNewBestSolutionInitialized = innerScore.isFullyAssigned();
        this.unassignedCount = innerScore.unassignedCount();
    }

    @Override
    public long getTimeMillisSpent() {
        return timeMillisSpent;
    }

    @Override
    public Solution_ getNewBestSolution() {
        return newBestSolution;
    }

    @Override
    public Score<?> getNewBestScore() {
        return newBestScore;
    }

    @Override
    public boolean isNewBestSolutionInitialized() {
        return isNewBestSolutionInitialized;
    }

    @Override
    public boolean isEveryProblemChangeProcessed() {
        return solver.isEveryProblemChangeProcessed();
    }

    /**
     * Returns the number of uninitialized planning variables in the {@link #getNewBestSolution()}.
     * <p>
     * This method is internal to the implementation and is not part of the public
     * {@link BestSolutionChangedEvent} interface.
     *
     * @return the count of unassigned variables, >= 0
     */
    public int getUnassignedCount() {
        return unassignedCount;
    }

}
