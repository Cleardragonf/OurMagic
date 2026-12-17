package com.ourmagic.magic.ritual;

public enum RitualDesign {
    TRANSMUTATION("Transmutation", 2, 2, 4, RitualCircleState.Consumption.REUSABLE, 0),
    SUMMONING("Summoning", 3, 2, 4, RitualCircleState.Consumption.SINGLE_USE, 1),
    LOCATION_PORTAL("Location Portal", 4, 3, 6, RitualCircleState.Consumption.REUSABLE, 0),
    REALM_GATEWAY("Realm Gateway", 6, 3, 8, RitualCircleState.Consumption.LIMITED_USES, 3),
    REALM_CREATION("Realm Creation", 6, 3, 8, RitualCircleState.Consumption.SINGLE_USE, 1);

    public final String label;
    public final int radius, rings, slots, uses;
    public final RitualCircleState.Consumption consumption;
    RitualDesign(String label, int radius, int rings, int slots, RitualCircleState.Consumption consumption, int uses) {
        this.label = label; this.radius = radius; this.rings = rings; this.slots = slots;
        this.consumption = consumption; this.uses = uses;
    }
    public RitualLayout layout() { return RitualLayout.circular(radius, rings, slots); }
    public RitualCircleState initialState() { return RitualCircleState.begin(consumption, uses); }
    public RitualDesign next() { return values()[(ordinal() + 1) % values().length]; }
    public static RitualDesign read(String name) {
        try { return valueOf(name); } catch (IllegalArgumentException e) { return TRANSMUTATION; }
    }
}
