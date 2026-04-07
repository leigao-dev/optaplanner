package org.optaplanner.core.impl.domain.entity.descriptor;

import java.util.function.ToIntFunction;

@FunctionalInterface
public interface PlanningPinToIndexReader extends ToIntFunction<Object> {
}
