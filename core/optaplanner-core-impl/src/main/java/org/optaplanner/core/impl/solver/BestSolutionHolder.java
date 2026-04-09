package org.optaplanner.core.impl.solver;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.UnaryOperator;

import org.optaplanner.core.api.solver.Solver;
import org.optaplanner.core.api.solver.change.ProblemChange;

/**
 * The goal of this class is to register problem changes and best solutions in a thread-safe way.
 * Problem changes are {@link #addProblemChange(Solver, ProblemChange) put in a queue}
 * and later associated with the best solution which contains them.
 * The best solution is associated with a version number
 * that is incremented each time a {@link #set new best solution is set}.
 * The best solution is {@link #take() taken} together with all problem changes
 * that were registered before the best solution was set.
 *
 * <p>
 * This class needs to be thread-safe.
 *
 * @param <Solution_>
 */
final class BestSolutionHolder<Solution_> {

    private final AtomicReference<BigInteger> lastProcessedVersion = new AtomicReference<>(BigInteger.valueOf(-1));

    // These references are non-final and being accessed from multiple threads,
    // therefore they need to be volatile and all access synchronized.
    // Both the map and the best solution are based on the current version,
    // and therefore access to both needs to be guarded by the same lock.
    // The version is BigInteger to avoid long overflow.
    private volatile SortedMap<BigInteger, List<CompletableFuture<Void>>> problemChangesPerVersionMap =
            createNewProblemChangesMap();
    private volatile VersionedBestSolution<Solution_> versionedBestSolution = null;
    private volatile BigInteger currentVersion = BigInteger.ZERO;

    private static SortedMap<BigInteger, List<CompletableFuture<Void>>> createNewProblemChangesMap() {
        return createNewProblemChangesMap(Collections.emptySortedMap());
    }

    private static SortedMap<BigInteger, List<CompletableFuture<Void>>>
            createNewProblemChangesMap(SortedMap<BigInteger, List<CompletableFuture<Void>>> map) {
        return new TreeMap<>(map);
    }

    synchronized boolean isEmpty() {
        return this.versionedBestSolution == null;
    }

    /**
     * @return the last best solution together with problem changes the solution contains.
     *         If there is no new best solution, returns null.
     */
    BestSolutionContainingProblemChanges<Solution_> take() {
        VersionedBestSolution<Solution_> latestVersionedBestSolution = resetVersionedBestSolution();
        if (latestVersionedBestSolution == null) {
            return null;
        }

        BigInteger bestSolutionVersion = latestVersionedBestSolution.getVersion();
        BigInteger latestProcessedVersion = this.lastProcessedVersion.getAndUpdate(
                current -> current.compareTo(bestSolutionVersion) > 0 ? current : bestSolutionVersion);
        if (latestProcessedVersion.compareTo(bestSolutionVersion) > 0) {
            // Corner case: The best solution has already been taken,
            // because a later take() was scheduled to run before an earlier take().
            // This causes the later take() to return the latest best solution and all the problem changes,
            // and the earlier best solution to be skipped entirely.
            return null;
        }
        // The map is replaced by a map containing only the problem changes that are not contained in the best solution.
        // This is fully synchronized, so no other thread can access the old map anymore.
        // The old map can then be processed by the current thread without synchronization.
        BigInteger boundaryVersion = bestSolutionVersion.add(BigInteger.ONE);
        SortedMap<BigInteger, List<CompletableFuture<Void>>> oldProblemChangesPerVersion =
                replaceMapSynchronized(map -> createNewProblemChangesMap(map.tailMap(boundaryVersion)));
        // At this point, the old map is not accessible to any other thread.
        // We also do not need to clear it, because this being the only reference,
        // garbage collector will do it for us.
        List<CompletableFuture<Void>> containedProblemChanges = new ArrayList<>();
        oldProblemChangesPerVersion.headMap(boundaryVersion)
                .values()
                .forEach(containedProblemChanges::addAll);
        return new BestSolutionContainingProblemChanges<>(latestVersionedBestSolution.getBestSolution(),
                containedProblemChanges);
    }

    private synchronized VersionedBestSolution<Solution_> resetVersionedBestSolution() {
        VersionedBestSolution<Solution_> old = this.versionedBestSolution;
        this.versionedBestSolution = null;
        return old;
    }

    private synchronized SortedMap<BigInteger, List<CompletableFuture<Void>>> replaceMapSynchronized(
            UnaryOperator<SortedMap<BigInteger, List<CompletableFuture<Void>>>> replaceFunction) {
        SortedMap<BigInteger, List<CompletableFuture<Void>>> oldMap = problemChangesPerVersionMap;
        problemChangesPerVersionMap = replaceFunction.apply(oldMap);
        return oldMap;
    }

    /**
     * Sets the new best solution if all known problem changes have been processed and thus are contained in this
     * best solution.
     *
     * @param bestSolution the new best solution that replaces the previous one if there is any
     * @param isEveryProblemChangeProcessed a supplier that tells if all problem changes have been processed
     */
    void set(Solution_ bestSolution, BooleanSupplier isEveryProblemChangeProcessed) {
        // The new best solution can be accepted only if there are no pending problem changes nor any additional
        // changes may come during this operation. Otherwise, a race condition might occur that leads to associating
        // problem changes with a solution that was created later, but does not contain them yet.
        // As a result, CompletableFutures representing these changes would be completed too early.
        //
        // Note: isEveryProblemChangeProcessed is called outside the synchronized block
        // to avoid holding the holder's lock while calling back into solver internals.
        if (isEveryProblemChangeProcessed.getAsBoolean()) {
            synchronized (this) {
                versionedBestSolution = new VersionedBestSolution<>(bestSolution, currentVersion);
                currentVersion = currentVersion.add(BigInteger.ONE);
            }
        }
    }

    /**
     * Adds a new problem change to a solver and registers the problem change to be later retrieved together with
     * a relevant best solution by the {@link #take()} method.
     *
     * @return CompletableFuture that will be completed after the best solution containing this change is passed to
     *         a user-defined Consumer.
     */
    CompletableFuture<Void> addProblemChange(Solver<Solution_> solver, ProblemChange<Solution_> problemChange) {
        CompletableFuture<Void> futureProblemChange = new CompletableFuture<>();
        synchronized (this) {
            List<CompletableFuture<Void>> futureProblemChangeList = problemChangesPerVersionMap.computeIfAbsent(
                    currentVersion, version -> new ArrayList<>());
            futureProblemChangeList.add(futureProblemChange);
            solver.addProblemChange(problemChange);
        }
        return futureProblemChange;
    }

    void cancelPendingChanges() {
        // We first replace the reference with a new map, fully synchronized.
        // Then we process the old map unsynchronized, which is safe because no one can access it anymore.
        replaceMapSynchronized(map -> createNewProblemChangesMap())
                .values()
                .stream()
                .flatMap(Collection::stream)
                .forEach(pendingProblemChange -> pendingProblemChange.cancel(false));
    }

    private static final class VersionedBestSolution<Solution_> {
        final Solution_ bestSolution;
        final BigInteger version;

        public VersionedBestSolution(Solution_ bestSolution, BigInteger version) {
            this.bestSolution = bestSolution;
            this.version = version;
        }

        public Solution_ getBestSolution() {
            return bestSolution;
        }

        public BigInteger getVersion() {
            return version;
        }
    }
}
