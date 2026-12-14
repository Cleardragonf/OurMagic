package com.ourmagic.magic.ritual;

/** Immutable lifecycle state. World storage and activation must be server authoritative. */
public record RitualCircleState(State state, int usesRemaining) {
    public enum State { DRAWING, DORMANT, ACTIVE, RUINED, CONSUMED }
    public enum Consumption { REUSABLE, SINGLE_USE, LIMITED_USES }

    // -1 denotes unlimited uses; zero denotes an exhausted circle.
    public RitualCircleState {
        if (state == null || usesRemaining < -1
                || (state == State.CONSUMED) != (usesRemaining == 0)) {
            throw new IllegalArgumentException("Invalid ritual circle state");
        }
    }

    public static RitualCircleState begin(Consumption policy, int limitedUses) {
        int uses = switch (policy) {
            case REUSABLE -> -1;
            case SINGLE_USE -> 1;
            case LIMITED_USES -> {
                if (limitedUses < 1) throw new IllegalArgumentException("Positive use limit required");
                yield limitedUses;
            }
        };
        return new RitualCircleState(State.DRAWING, uses);
    }

    public RitualCircleState finishDrawing() {
        require(State.DRAWING);
        return new RitualCircleState(State.DORMANT, usesRemaining);
    }

    public RitualCircleState activate() {
        require(State.DORMANT);
        return new RitualCircleState(State.ACTIVE, usesRemaining);
    }

    /** Call only after the ritual result has committed successfully. */
    public RitualCircleState complete() {
        require(State.ACTIVE);
        int remaining = usesRemaining == -1 ? -1 : usesRemaining - 1;
        return new RitualCircleState(remaining == 0 ? State.CONSUMED : State.DORMANT, remaining);
    }

    public RitualCircleState interrupt() {
        require(State.ACTIVE);
        return new RitualCircleState(State.DORMANT, usesRemaining);
    }

    /** Water, broken supporting terrain, or incomplete inscription invalidates the design. */
    public RitualCircleState ruin() {
        return state == State.CONSUMED ? this : new RitualCircleState(State.RUINED, usesRemaining);
    }

    private void require(State expected) {
        if (state != expected) throw new IllegalStateException("Expected " + expected + ", got " + state);
    }
}
