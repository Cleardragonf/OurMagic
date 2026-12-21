package com.ourmagic.magic.village;

/** Stages are ordered; no demolition permission can be inferred from population alone. */
public final class VillageExpansionPolicy {
    private VillageExpansionPolicy() {}
    public enum Stage { OUTER_WALL, TOWERS, VERIFY_DEFENSE, RETIRE_INNER_WALL, ROADS, HOUSING }
    public static Stage next(boolean wallComplete, boolean towersComplete,
                             boolean defensesVerified, boolean innerWallRetired, boolean roadsComplete) {
        if (!wallComplete) return Stage.OUTER_WALL;
        if (!towersComplete) return Stage.TOWERS;
        if (!defensesVerified) return Stage.VERIFY_DEFENSE;
        if (!innerWallRetired) return Stage.RETIRE_INNER_WALL;
        if (!roadsComplete) return Stage.ROADS;
        return Stage.HOUSING;
    }
    public static boolean mayRetireWall(boolean wallComplete, boolean towersComplete,
                                        boolean defensesVerified, boolean raidActive,
                                        boolean owned, boolean strictlyInsideReplacement) {
        return wallComplete && towersComplete && defensesVerified && !raidActive
            && owned && strictlyInsideReplacement;
    }
}
