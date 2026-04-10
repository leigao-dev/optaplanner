package org.optaplanner.core.impl.solver;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

final class ConsumerSupport<Solution_, ProblemId_> implements AutoCloseable {

    private final ProblemId_ problemId;
    private final Consumer<? super Solution_> bestSolutionConsumer;
    private final Consumer<? super Solution_> finalBestSolutionConsumer;
    private final BiConsumer<? super ProblemId_, ? super Throwable> exceptionHandler;
    private final Semaphore activeConsumption = new Semaphore(1);
    private final BestSolutionHolder<Solution_> bestSolutionHolder;
    private final ExecutorService consumerExecutor = Executors.newSingleThreadExecutor();

    public ConsumerSupport(ProblemId_ problemId, Consumer<? super Solution_> bestSolutionConsumer,
            Consumer<? super Solution_> finalBestSolutionConsumer,
            BiConsumer<? super ProblemId_, ? super Throwable> exceptionHandler,
            BestSolutionHolder<Solution_> bestSolutionHolder) {
        this.problemId = problemId;
        this.bestSolutionConsumer = bestSolutionConsumer;
        this.finalBestSolutionConsumer = finalBestSolutionConsumer == null ? finalBestSolution -> {
        } : finalBestSolutionConsumer;
        this.exceptionHandler = exceptionHandler;
        this.bestSolutionHolder = bestSolutionHolder;
    }

    // Called on the Solver thread.
    void consumeIntermediateBestSolution(Solution_ bestSolution, BooleanSupplier isEveryProblemChangeProcessed) {
        /*
         * If the bestSolutionConsumer is not provided, the best solution is still set for the purpose of recording
         * problem changes.
         */
        bestSolutionHolder.set(bestSolution, isEveryProblemChangeProcessed);
        if (bestSolutionConsumer != null) {
            tryConsumeWaitingIntermediateBestSolution();
        }
    }

    // Called on the Solver thread after Solver#solve() returns.
    void consumeFinalBestSolution(Solution_ finalBestSolution) {
        try {
            // Wait for the previous consumption to complete.
            // As the solver has already finished, holding the solver thread is not an issue.
            activeConsumption.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted when waiting for the final best solution consumption.");
        }
        // Make sure the final best solution is consumed by the intermediate best solution consumer first.
        // Situation:
        // The consumer is consuming the last but one best solution. The final best solution is waiting for the consumer.
        // The isShutdown() guard handles the case where SolverManager.close() or a forced shutdown
        // races with this solver thread's local currentConsumerSupport termination path.
        if (bestSolutionConsumer != null && !consumerExecutor.isShutdown()) {
            scheduleIntermediateBestSolutionConsumption();
        }
        // Submitted to the same single-thread executor; FIFO guarantees this runs after the intermediate above.
        if (!consumerExecutor.isShutdown()) {
            scheduleFinalBestSolutionConsumption(finalBestSolution)
                    .whenComplete((unused, throwable) -> activeConsumption.release());
        } else {
            // Executor already shut down (e.g., from a concurrent SolverManager.close());
            // just release the permit so close() can proceed.
            activeConsumption.release();
        }
    }

    /**
     * Schedules the final best solution consumption on the consumer executor.
     * After the final consumption, remaining problem changes (if any) are completed or cancelled,
     * and the consumer executor is shut down.
     */
    private CompletableFuture<Void> scheduleFinalBestSolutionConsumption(Solution_ finalBestSolution) {
        return CompletableFuture.runAsync(() -> {
            try {
                finalBestSolutionConsumer.accept(finalBestSolution);
            } catch (Throwable throwable) {
                if (exceptionHandler != null) {
                    exceptionHandler.accept(problemId, throwable);
                }
            }
        }, consumerExecutor)
                .whenComplete((unused, throwable) -> {
                    // If there is no intermediate best solution consumer, complete the problem changes now.
                    if (bestSolutionConsumer == null) {
                        BestSolutionContainingProblemChanges<Solution_> holder = bestSolutionHolder.take();
                        if (holder != null) {
                            holder.completeProblemChanges();
                        }
                    }
                    // Cancel problem changes that arrived after the solver terminated.
                    bestSolutionHolder.cancelPendingChanges();
                    consumerExecutor.shutdownNow();
                });
    }

    // Called both on the Solver thread and the Consumer thread.
    private void tryConsumeWaitingIntermediateBestSolution() {
        if (bestSolutionHolder.isEmpty()) {
            return; // There is no best solution to consume.
        }
        if (activeConsumption.tryAcquire()) {
            scheduleIntermediateBestSolutionConsumption()
                    .whenCompleteAsync((unused, throwable) -> {
                        activeConsumption.release();
                        tryConsumeWaitingIntermediateBestSolution();
                    }, consumerExecutor);
        }
    }

    /**
     * Called both on the Solver thread and the Consumer thread.
     * Don't call without locking, otherwise multiple consumptions may be scheduled.
     */
    private CompletableFuture<Void> scheduleIntermediateBestSolutionConsumption() {
        return CompletableFuture.runAsync(() -> {
            BestSolutionContainingProblemChanges<Solution_> bestSolutionContainingProblemChanges =
                    bestSolutionHolder.take();
            if (bestSolutionContainingProblemChanges != null) {
                try {
                    bestSolutionConsumer.accept(bestSolutionContainingProblemChanges.getBestSolution());
                    bestSolutionContainingProblemChanges.completeProblemChanges();
                } catch (Throwable throwable) {
                    if (exceptionHandler != null) {
                        exceptionHandler.accept(problemId, throwable);
                    }
                    bestSolutionContainingProblemChanges.completeProblemChangesExceptionally(throwable);
                }
            }
        }, consumerExecutor);
    }

    @Override
    public void close() {
        if (consumerExecutor.isShutdown()) {
            return;
        }
        try {
            // Block until the active consumption completes.
            // close() is called from solvingTerminated() after the solver has stopped,
            // so waiting here does not block solver progress.
            activeConsumption.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted when closing the consumer.", e);
        } finally {
            bestSolutionHolder.cancelPendingChanges();
            consumerExecutor.shutdownNow();
            activeConsumption.release();
        }
    }

    private void disposeConsumerThread() {
        consumerExecutor.shutdownNow();
    }
}
