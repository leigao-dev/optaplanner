package org.optaplanner.core.impl.testutil;

/**
 * Interface for objects that can be identified by a code string.
 * Used for testing assertions.
 */
public interface CodeAssertable {

    String getCode();

    /**
     * Converts an object to CodeAssertable.
     * If the object is already CodeAssertable, returns it directly.
     * Otherwise, throws an exception.
     */
    static CodeAssertable convert(Object o) {
        if (o instanceof CodeAssertable) {
            return (CodeAssertable) o;
        }
        throw new IllegalArgumentException("Object " + o + " does not implement CodeAssertable");
    }

}
