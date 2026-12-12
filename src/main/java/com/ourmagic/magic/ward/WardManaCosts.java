package com.ourmagic.magic.ward;

import com.ourmagic.magic.energy.MagicEnergyType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Elemental mana recipes for permanent Ward Core modules.
 *
 * Ward modules do not pay a universal "MF" tax. Each effect is powered by the
 * mana that conceptually creates or counters that effect. Complex wards can
 * require multiple mana types at the same time.
 */
public final class WardManaCosts {
    private static final Map<String, Map<MagicEnergyType, Integer>> PASSIVE = Map.ofEntries(
            Map.entry("alarm", cost(MagicEnergyType.ARCANE, 2)),
            Map.entry("anti_decay", cost(MagicEnergyType.LIFE, 3)),
            Map.entry("anti_explosion", cost(MagicEnergyType.EARTH, 2)),
            Map.entry("anti_fire", cost(MagicEnergyType.WATER, 4)),
            Map.entry("anti_grief", cost(MagicEnergyType.EARTH, 2, MagicEnergyType.ARCANE, 2)),
            Map.entry("anti_magic", cost(MagicEnergyType.ARCANE, 3, MagicEnergyType.DARK, 3)),
            Map.entry("anti_projectile", cost(MagicEnergyType.STORM, 2, MagicEnergyType.EARTH, 2)),
            Map.entry("anti_summon", cost(MagicEnergyType.ARCANE, 2, MagicEnergyType.DARK, 2)),
            Map.entry("anti_teleport", cost(MagicEnergyType.ARCANE, 2, MagicEnergyType.EARTH, 2)),
            Map.entry("anti_water", cost(MagicEnergyType.FIRE, 3, MagicEnergyType.EARTH, 2)),
            Map.entry("air", cost(MagicEnergyType.WATER, 2, MagicEnergyType.STORM, 2)),
            Map.entry("air_bubble", cost(MagicEnergyType.WATER, 6, MagicEnergyType.STORM, 4)),
            Map.entry("camouflage", cost(MagicEnergyType.ARCANE, 5, MagicEnergyType.DARK, 3)),
            Map.entry("cleanse", cost(MagicEnergyType.LIFE, 2, MagicEnergyType.ARCANE, 2)),
            Map.entry("dark", cost(MagicEnergyType.DARK, 4)),
            Map.entry("dispel", cost(MagicEnergyType.ARCANE, 5)),
            Map.entry("entry_filter", cost(MagicEnergyType.EARTH, 2, MagicEnergyType.ARCANE, 2)),
            Map.entry("fertility", cost(MagicEnergyType.LIFE, 3, MagicEnergyType.EARTH, 2)),
            Map.entry("freeze", cost(MagicEnergyType.WATER, 3, MagicEnergyType.ARCANE, 2)),
            Map.entry("grow", cost(MagicEnergyType.LIFE, 3, MagicEnergyType.EARTH, 1)),
            Map.entry("item_guard", cost(MagicEnergyType.EARTH, 1, MagicEnergyType.ARCANE, 1)),
            Map.entry("light", cost(MagicEnergyType.ARCANE, 5, MagicEnergyType.LIFE, 3)),
            Map.entry("lockdown", cost(MagicEnergyType.EARTH, 3, MagicEnergyType.DARK, 3)),
            Map.entry("mana_drain", cost(MagicEnergyType.DARK, 3, MagicEnergyType.ARCANE, 2)),
            Map.entry("reflect_projectile", cost(MagicEnergyType.STORM, 3, MagicEnergyType.ARCANE, 2)),
            Map.entry("reveal", cost(MagicEnergyType.ARCANE, 2, MagicEnergyType.LIFE, 2)),
            Map.entry("sanctuary", cost(MagicEnergyType.LIFE, 4, MagicEnergyType.ARCANE, 2)),
            Map.entry("stasis", cost(MagicEnergyType.DARK, 3, MagicEnergyType.ARCANE, 2)),
            Map.entry("storage_lock", cost(MagicEnergyType.EARTH, 1, MagicEnergyType.ARCANE, 1)),
            Map.entry("temporal", cost(MagicEnergyType.ARCANE, 4, MagicEnergyType.DARK, 3)),
            Map.entry("thaw", cost(MagicEnergyType.FIRE, 2, MagicEnergyType.WATER, 2)),
            Map.entry("weakening", cost(MagicEnergyType.DARK, 2, MagicEnergyType.LIFE, 2)),
            Map.entry("weather", cost(MagicEnergyType.STORM, 2, MagicEnergyType.ARCANE, 2))
    );

    private static final Map<String, Map<MagicEnergyType, Integer>> ACTIVE = Map.ofEntries(
            Map.entry("agility", cost(MagicEnergyType.STORM, 7, MagicEnergyType.LIFE, 5)),
            Map.entry("anchor", cost(MagicEnergyType.EARTH, 8, MagicEnergyType.ARCANE, 6)),
            Map.entry("alarm", cost(MagicEnergyType.ARCANE, 10)),
            Map.entry("anti_decay", cost(MagicEnergyType.LIFE, 10)),
            Map.entry("anti_explosion", cost(MagicEnergyType.EARTH, 18)),
            Map.entry("anti_grief", cost(MagicEnergyType.EARTH, 7, MagicEnergyType.ARCANE, 5)),
            Map.entry("anti_magic", cost(MagicEnergyType.ARCANE, 14, MagicEnergyType.DARK, 10)),
            Map.entry("anti_projectile", cost(MagicEnergyType.STORM, 8, MagicEnergyType.EARTH, 6)),
            Map.entry("anti_summon", cost(MagicEnergyType.ARCANE, 10, MagicEnergyType.DARK, 8)),
            Map.entry("anti_teleport", cost(MagicEnergyType.ARCANE, 10, MagicEnergyType.EARTH, 8)),
            Map.entry("arrow", cost(MagicEnergyType.STORM, 4, MagicEnergyType.DARK, 3)),
            Map.entry("bind", cost(MagicEnergyType.EARTH, 7, MagicEnergyType.DARK, 8)),
            Map.entry("blast", cost(MagicEnergyType.STORM, 9, MagicEnergyType.DARK, 8)),
            Map.entry("blastguard", cost(MagicEnergyType.EARTH, 10, MagicEnergyType.LIFE, 8)),
            Map.entry("blind", cost(MagicEnergyType.DARK, 11)),
            Map.entry("charm", cost(MagicEnergyType.ARCANE, 10, MagicEnergyType.LIFE, 6)),
            Map.entry("cleanse", cost(MagicEnergyType.LIFE, 7, MagicEnergyType.ARCANE, 5)),
            Map.entry("curse", cost(MagicEnergyType.DARK, 9, MagicEnergyType.ARCANE, 6)),
            Map.entry("disarm", cost(MagicEnergyType.DARK, 9, MagicEnergyType.ARCANE, 9)),
            Map.entry("dark", cost(MagicEnergyType.DARK, 12)),
            Map.entry("dispel", cost(MagicEnergyType.ARCANE, 18)),
            Map.entry("entry_filter", cost(MagicEnergyType.EARTH, 8, MagicEnergyType.ARCANE, 8)),
            Map.entry("fallguard", cost(MagicEnergyType.STORM, 7, MagicEnergyType.LIFE, 5)),
            Map.entry("fire", cost(MagicEnergyType.FIRE, 6, MagicEnergyType.DARK, 4)),
            Map.entry("fireball", cost(MagicEnergyType.FIRE, 8, MagicEnergyType.DARK, 5)),
            Map.entry("fireguard", cost(MagicEnergyType.WATER, 7, MagicEnergyType.LIFE, 5)),
            Map.entry("fortify", cost(MagicEnergyType.EARTH, 10, MagicEnergyType.LIFE, 8)),
            Map.entry("gravity", cost(MagicEnergyType.EARTH, 10, MagicEnergyType.DARK, 8)),
            Map.entry("heal", cost(MagicEnergyType.LIFE, 14)),
            Map.entry("hex", cost(MagicEnergyType.DARK, 8, MagicEnergyType.ARCANE, 6)),
            Map.entry("item_guard", cost(MagicEnergyType.EARTH, 4, MagicEnergyType.ARCANE, 4)),
            Map.entry("light", cost(MagicEnergyType.ARCANE, 5, MagicEnergyType.LIFE, 3)),
            Map.entry("levitate", cost(MagicEnergyType.STORM, 9, MagicEnergyType.ARCANE, 6)),
            Map.entry("life_ward", cost(MagicEnergyType.LIFE, 14, MagicEnergyType.EARTH, 10)),
            Map.entry("lifedrain", cost(MagicEnergyType.DARK, 10, MagicEnergyType.LIFE, 8)),
            Map.entry("lightning", cost(MagicEnergyType.STORM, 15, MagicEnergyType.DARK, 10)),
            Map.entry("lockdown", cost(MagicEnergyType.EARTH, 8, MagicEnergyType.DARK, 10)),
            Map.entry("mana_drain", cost(MagicEnergyType.DARK, 8, MagicEnergyType.ARCANE, 6)),
            Map.entry("mana_shield", cost(MagicEnergyType.ARCANE, 9, MagicEnergyType.EARTH, 7)),
            Map.entry("manaburn", cost(MagicEnergyType.DARK, 9, MagicEnergyType.FIRE, 9)),
            Map.entry("missile", cost(MagicEnergyType.ARCANE, 4, MagicEnergyType.DARK, 2)),
            Map.entry("nullify", cost(MagicEnergyType.ARCANE, 14)),
            Map.entry("overload", cost(MagicEnergyType.STORM, 9, MagicEnergyType.ARCANE, 6, MagicEnergyType.DARK, 5)),
            Map.entry("push", cost(MagicEnergyType.STORM, 8)),
            Map.entry("regenerate", cost(MagicEnergyType.LIFE, 25)),
            Map.entry("reflect", cost(MagicEnergyType.STORM, 8, MagicEnergyType.ARCANE, 8)),
            Map.entry("reflect_projectile", cost(MagicEnergyType.STORM, 10, MagicEnergyType.ARCANE, 8)),
            Map.entry("reveal", cost(MagicEnergyType.ARCANE, 5, MagicEnergyType.LIFE, 5)),
            Map.entry("sanctuary", cost(MagicEnergyType.LIFE, 10, MagicEnergyType.ARCANE, 6)),
            Map.entry("silence", cost(MagicEnergyType.DARK, 9, MagicEnergyType.ARCANE, 8)),
            Map.entry("stasis", cost(MagicEnergyType.DARK, 8, MagicEnergyType.ARCANE, 6)),
            Map.entry("temporal", cost(MagicEnergyType.ARCANE, 5, MagicEnergyType.DARK, 3)),
            Map.entry("storage_lock", cost(MagicEnergyType.EARTH, 4, MagicEnergyType.ARCANE, 4)),
            Map.entry("stun", cost(MagicEnergyType.DARK, 10, MagicEnergyType.STORM, 15)),
            Map.entry("weakening", cost(MagicEnergyType.DARK, 7, MagicEnergyType.LIFE, 5)),
            Map.entry("weather", cost(MagicEnergyType.STORM, 7, MagicEnergyType.ARCANE, 5))
    );

    private WardManaCosts() {
    }

    public static Map<MagicEnergyType, Integer> passive(String payloadKey) {
        return PASSIVE.getOrDefault(payloadKey, Map.of());
    }

    public static Map<MagicEnergyType, Integer> active(String payloadKey) {
        return ACTIVE.getOrDefault(payloadKey, Map.of());
    }

    public static Set<MagicEnergyType> types(String payloadKey) {
        Set<MagicEnergyType> types = new LinkedHashSet<>();
        types.addAll(passive(payloadKey).keySet());
        types.addAll(active(payloadKey).keySet());
        return Collections.unmodifiableSet(types);
    }

    public static String displayTypes(String payloadKey) {
        Set<MagicEnergyType> types = types(payloadKey);
        if (types.isEmpty()) {
            return "Arcane";
        }
        return types.stream().map(MagicEnergyType::displayName).collect(Collectors.joining(" + "));
    }

    public static int passiveTotal(String payloadKey) {
        return passive(payloadKey).values().stream().mapToInt(Integer::intValue).sum();
    }

    public static int activeTotal(String payloadKey) {
        return active(payloadKey).values().stream().mapToInt(Integer::intValue).sum();
    }

    public static MagicEnergyType primaryType(String payloadKey) {
        return types(payloadKey).stream().findFirst().orElse(MagicEnergyType.ARCANE);
    }

    public static String displayPassive(String payloadKey) {
        return format(passive(payloadKey), "/s");
    }

    public static String displayActive(String payloadKey) {
        return format(active(payloadKey), "/use");
    }

    public static String format(Map<MagicEnergyType, Integer> costs, String suffix) {
        if (costs.isEmpty()) {
            return "None";
        }
        return costs.entrySet().stream()
                .map(entry -> entry.getValue() + " " + entry.getKey().displayName())
                .collect(Collectors.joining(" + ")) + suffix;
    }

    private static Map<MagicEnergyType, Integer> cost(MagicEnergyType type, int amount) {
        return Map.of(type, amount);
    }

    private static Map<MagicEnergyType, Integer> cost(MagicEnergyType typeA, int amountA,
                                                       MagicEnergyType typeB, int amountB) {
        Map<MagicEnergyType, Integer> costs = new LinkedHashMap<>();
        costs.put(typeA, amountA);
        costs.put(typeB, amountB);
        return Collections.unmodifiableMap(costs);
    }

    private static Map<MagicEnergyType, Integer> cost(MagicEnergyType typeA, int amountA,
                                                       MagicEnergyType typeB, int amountB,
                                                       MagicEnergyType typeC, int amountC) {
        Map<MagicEnergyType, Integer> costs = new LinkedHashMap<>();
        costs.put(typeA, amountA);
        costs.put(typeB, amountB);
        costs.put(typeC, amountC);
        return Collections.unmodifiableMap(costs);
    }
}
