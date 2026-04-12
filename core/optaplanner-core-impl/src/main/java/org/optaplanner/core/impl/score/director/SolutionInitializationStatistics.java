package org.optaplanner.core.impl.score.director;

/**
 * Statistics about the initialization state of a solution.
 *
 * @param genuineEntityCount the number of genuine planning entities
 * @param shadowEntityCount the number of shadow planning entities
 * @param uninitializedEntityCount the number of entities with at least one uninitialized variable
 * @param uninitializedVariableCount the number of uninitialized planning variables.
 *        Zero if unassigned values are allowed.
 * @param unassignedValueCount how many values aren't in any list variable,
 *        assuming unassigned values aren't allowed. Otherwise zero.
 * @param notInAnyListValueCount how many values aren't in any list variable,
 *        regardless of whether unassigned values are allowed.
 */
public record SolutionInitializationStatistics(int genuineEntityCount, int shadowEntityCount, int uninitializedEntityCount,
        int uninitializedVariableCount, int unassignedValueCount, int notInAnyListValueCount) {

    public int getInitCount() {
        return uninitializedVariableCount + uninitializedEntityCount;
    }

    public boolean isInitialized() {
        return getInitCount() == 0;
    }

}
