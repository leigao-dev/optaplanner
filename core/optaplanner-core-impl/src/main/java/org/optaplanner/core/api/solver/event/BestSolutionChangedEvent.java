package org.optaplanner.core.api.solver.event;

import org.optaplanner.core.api.domain.solution.PlanningSolution;
import org.optaplanner.core.api.score.Score;
import org.optaplanner.core.api.solver.Solver;

/**
 * Delivered when the {@link PlanningSolution best solution} changes during solving.
 * Delivered in the solver thread (which is the thread that calls {@link Solver#solve}).
 *
 * @param <Solution_> the solution type, the class with the {@link PlanningSolution} annotation
 */
public interface BestSolutionChangedEvent<Solution_> {

    /**
     * @return {@code >= 0}, the amount of millis spent since the {@link Solver} started
     *         until {@link #getNewBestSolution()} was found
     */
    long getTimeMillisSpent();

    /**
     * Note that:
     * <ul>
     * <li>In real-time planning, not all {@link ProblemChanges}s might be processed:
     * check {@link #isEveryProblemChangeProcessed()}.</li>
     * <li>this {@link PlanningSolution} might be uninitialized: check {@link #isNewBestSolutionInitialized()}.</li>
     * <li>this {@link PlanningSolution} might be infeasible: check {@link Score#isFeasible()}.</li>
     * </ul>
     *
     * @return never null
     */
    Solution_ getNewBestSolution();

    /**
     * Returns the {@link Score} of the {@link #getNewBestSolution()}.
     * <p>
     * This is useful for generic code, which doesn't know the type of the {@link PlanningSolution}
     * to retrieve the {@link Score} from the {@link #getNewBestSolution()} easily.
     *
     * @return never null, because at this point it's always already calculated
     */
    Score<?> getNewBestScore();

    /**
     * Returns whether the {@link #getNewBestSolution()} is fully initialized
     * (all planning variables have a value assigned).
     *
     * @return true if fully initialized
     */
    boolean isNewBestSolutionInitialized();

    /**
     * @return As defined by {@link Solver#isEveryProblemChangeProcessed()}
     * @see Solver#isEveryProblemChangeProcessed()
     */
    boolean isEveryProblemChangeProcessed();

}
