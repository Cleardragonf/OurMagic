package com.ourmagic.magic.village;

/** Additional units per vanilla wave; difficulty 1=easy, 2=normal, 3=hard. */
public final class VillageRaidPolicy {
    private VillageRaidPolicy() {}
    public enum Unit { THRALL, RANGER, ARCANIST, GOLEM }
    public static java.util.List<Unit> reinforcements(int wave, int difficulty) {
        if (wave < 1 || difficulty < 1) return java.util.List.of();
        if (wave <= 2) return java.util.List.of(Unit.THRALL);
        if (wave <= 4) return difficulty >= 2 ? java.util.List.of(Unit.THRALL, Unit.RANGER) : java.util.List.of(Unit.RANGER);
        if (wave <= 6) return java.util.List.of(Unit.RANGER, Unit.ARCANIST);
        return difficulty >= 3 ? java.util.List.of(Unit.THRALL, Unit.ARCANIST, Unit.GOLEM)
            : java.util.List.of(Unit.RANGER, Unit.GOLEM);
    }
}
