package org.optaplanner.core.impl.score.director;

/**
 * Statistics about solution initialization state.
 *
 * @param genuineEntityCount number of genuine planning entities
 * @param shadowEntityCount number of shadow entities
 * @param uninitializedEntityCount number of entities with at least one uninitialized variable
 * @param uninitializedVariableCount total uninitialized variables (zero if unassigned values are allowed)
 * @param unassignedValueCount values not in any list variable (zero if unassigned values are allowed)
 * @param notInAnyListValueCount values not in any list variable, regardless of unassigned values setting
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
