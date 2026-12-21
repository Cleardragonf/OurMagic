package com.ourmagic.cooking;

/** Optional preparation actions; ordinary ingredients remain valid. */
public enum PreparationTechnique {
    CHOP("Chop", 3),
    SLICE("Slice", 3),
    CRUSH("Crush", 4),
    KNEAD("Knead", 5),
    MIX("Mix", 3);

    private final String label;
    private final int requiredActions;

    PreparationTechnique(String label, int requiredActions) {
        this.label = label;
        this.requiredActions = requiredActions;
    }

    public String label() { return label; }
    public int requiredActions() { return requiredActions; }
    public int advance(int progress) {
        return Math.min(requiredActions, Math.max(0, Math.min(progress, requiredActions)) + 1);
    }
    public boolean complete(int progress) { return progress >= requiredActions; }
}
