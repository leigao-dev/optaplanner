package org.optaplanner.core.impl.heuristic.selector.list;

/**
 * Points to a list variable position specified by an entity and an index.
 * An unassigned destination is represented by {@code entity == null}.
 */
public final class ElementRef {

    private static final ElementRef UNASSIGNED = new ElementRef(null, -1);

    private final Object entity;
    private final int index;

    private ElementRef(Object entity, int index) {
        this.entity = entity;
        this.index = index;
    }

    public static ElementRef of(Object entity, int index) {
        return new ElementRef(entity, index);
    }

    /**
     * Returns a singleton element reference representing an unassigned destination.
     * This is used when {@code allowsUnassignedValues = true} to give the solver
     * the option to leave a value unassigned.
     */
    public static ElementRef unassigned() {
        return UNASSIGNED;
    }

    /**
     * Returns true if this element reference points to an unassigned destination.
     */
    public boolean isUnassigned() {
        return entity == null;
    }

    public Object getEntity() {
        return entity;
    }

    public int getIndex() {
        return index;
    }

    @Override
    public String toString() {
        if (isUnassigned()) {
            return "unassigned";
        }
        return entity + "[" + index + "]";
    }
}
