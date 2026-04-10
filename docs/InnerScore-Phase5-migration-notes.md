# InnerScore Phase 5 Migration Notes

## Overview

This document describes the breaking changes in Phase 5 of the InnerScore migration.
The goal is to make `InnerScore` the sole source of initialization truth within the solver,
eliminating all remaining dual-track logic where raw `Score` was still used for initialization checks.

## Breaking Changes

### 1. `Score.isSolutionInitialized()` no longer used in solver internal logic

All internal solver logic that previously checked `rawScore.isSolutionInitialized()` now uses
`InnerScore.isFullyAssigned()`. The raw `Score` no longer carries initialization state
for solver-internal purposes.

**Impact**: External code that reads `Score` from `@PlanningScore` fields will still see the raw
score (always with `initScore=0`). The `unassignedCount` is tracked separately in `InnerScore`.

### 2. `updateBestSolutionAndFire(SolverScope)` now only fires on improvement

Previously this method always recalculated and fired an event. Now it compares the new
`InnerScore` against the current best and returns early if no improvement occurred.

**Impact**: This prevents duplicate `BestSolutionChangedEvent` firing at CH phase end when the
best solution was already updated silently during the CH step.

### 3. ExhaustiveSearchNode now stores `InnerScore`

`ExhaustiveSearchNode` gained an `InnerScore<?> innerScore` field. The existing `getScore()`/
`setScore()` methods remain as backward-compatible bridges that wrap/unwrap `InnerScore`.

**Migration**: Code that directly manipulated `node.setScore(...)` should use
`node.setInnerScore(...)` if `unassignedCount` information needs to be preserved.

### 4. CH Forager `withInitScore(0)` removed

`DefaultConstructionHeuristicForager` previously called `withInitScore(0)` on scores before
comparing or checking feasibility. Since `getScore()` now returns `innerScore.raw()` which
always has `initScore=0`, these calls are no-ops and have been removed for clarity.

**Migration**: Tests that used `SimpleScore.ofUninitialized(init, score)` or similar should
now use `SimpleScore.of(score)` to reflect the actual runtime behavior.

## Files Changed

### Core engine (main)
| File | Change |
|------|--------|
| `LocalSearchDecider` | `moveScope.setInnerScore(score)`, undo assertion uses real InnerScore |
| `MultiThreadedLocalSearchDecider` | `moveScope.setInnerScore(result.getScore())` |
| `ConstructionHeuristicDecider` | `moveScope.setInnerScore(score)`, undo assertion uses real InnerScore |
| `MultiThreadedConstructionHeuristicDecider` | `moveScope.setInnerScore(result.getScore())` |
| `AbstractPhase` | `collectMetrics` uses `getInnerScore().isFullyAssigned()`; assertions pass real InnerScore |
| `DefaultConstructionHeuristicPhase` | `phaseEnded` uses `getStartingInnerScore().isFullyAssigned()` |
| `BestSolutionRecaller` | `updateBestSolutionAndFire` only fires on improvement |
| `ExhaustiveSearchNode` | Added `InnerScore<?> innerScore` field with getter/setter |
| `ExhaustiveSearchDecider` | All `setScore` → `setInnerScore`; undo assertion uses real InnerScore |
| `ExhaustiveSearchStepScope` | Added `getStartingStepInnerScore()` method |
| `DefaultExhaustiveSearchPhase` | `initStartNode` uses `setInnerScore` |
| `DefaultConstructionHeuristicForager` | Removed redundant `withInitScore(0)` calls (raw Score already has initScore=0) |
| `BestScoreFeasibleTermination` | Removed dead `isSolutionInitialized()` check in time gradient calculation |
| `DepthFirstNodeComparator` | Compares by `unassignedCount` first, then raw score |
| `BreadthFirstNodeComparator` | Same |
| `ScoreFirstNodeComparator` | Same |
| `OptimisticBoundFirstNodeComparator` | Same |

### Tests
| File | Change |
|------|--------|
| `AbstractNodeComparatorTest` | Added `getInnerScore()` mock returning `InnerScore.fullyAssigned(score)` |
| `DefaultConstructionHeuristicForagerTest` | Changed `ofUninitialized(init, score)` → `of(score)` to reflect raw Score semantics |

## What Was NOT Changed

- `ListVariableStateSupply` — list-local unassigned tracking, independent from solver-level InnerScore
- `ScoreBounder` interface — still uses raw `Score` for optimistic/pessimistic bound calculations (projections, not actual state)
- `BestScoreFeasibleTermination.calculateFeasibilityTimeGradient` — arithmetic logic unchanged, only removed the dead `isSolutionInitialized()` check (raw Score always has `initScore=0`)
- Public API `getBestScore()`, `getNewBestScore()` — backward-compatible bridges returning `raw()`

## Score Comparison Semantics

### Node Comparators (Exhaustive Search)

Node comparators now use a two-level comparison:
1. **First**: `unassignedCount` — fewer unassigned variables wins (higher priority for exploration)
2. **Second**: `rawScore.withInitScore(0)` — raw score value, stripped of init prefix

This preserves the original ES behavior where initScore was normalized away before comparison,
while adding the new `unassignedCount` awareness for proper initialization ordering.
