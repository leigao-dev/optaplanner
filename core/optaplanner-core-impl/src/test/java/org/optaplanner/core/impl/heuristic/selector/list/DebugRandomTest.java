package org.optaplanner.core.impl.heuristic.selector.list;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Debug test to trace random value usage order.
 */
public class DebugRandomTest extends Random {
    private final List<String> callLog = new ArrayList<>();
    private int intCallCount = 0;
    private int longCallCount = 0;

    public DebugRandomTest() {
        super(0);
    }

    @Override
    public int nextInt(int bound) {
        intCallCount++;
        int value = super.nextInt(bound);
        String log = "nextInt(" + bound + ") = " + value + " [call #" + intCallCount + "]";
        callLog.add(log);
        System.out.println("  Random: " + log);
        return value;
    }

    @Override
    public long nextLong() {
        longCallCount++;
        long value = super.nextLong();
        String log = "nextLong() = " + value + " [call #" + longCallCount + "]";
        callLog.add(log);
        System.out.println("  Random: " + log);
        return value;
    }

    public List<String> getCallLog() {
        return callLog;
    }
}
