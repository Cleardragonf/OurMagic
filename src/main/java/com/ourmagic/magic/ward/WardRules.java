package com.ourmagic.magic.ward;

import com.ourmagic.magic.SpellRegistry;

import java.util.List;
import java.util.Set;

/** Shared rules that distinguish permanent territory modules from entity-triggered ward traps. */
public final class WardRules {
    private static final Set<String> ENVIRONMENT_PAYLOADS = Set.of(
            "anti_fire", "anti_water", "anti_explosion", "anti_magic", "anti_grief",
            "anti_projectile", "anti_teleport", "anti_decay", "anti_summon",
            "air", "air_bubble", "weather", "item_guard", "storage_lock",
            "grow", "freeze", "thaw", "light", "fertility", "camouflage", "temporal"
    );

    private WardRules() {
    }

    public static boolean isEnvironmentalPayload(String payload) {
        return ENVIRONMENT_PAYLOADS.contains(payload);
    }

    public static boolean isEnvironmentalRecipe(String spellKey) {
        List<String> payloads = SpellRegistry.payloadParts(spellKey).stream()
                .filter(payload -> !payload.equals("ward"))
                .toList();
        return !payloads.isEmpty() && payloads.stream().allMatch(WardRules::isEnvironmentalPayload);
    }

    public static String categoryFor(String spellKey) {
        return isEnvironmentalRecipe(spellKey) ? "ENVIRONMENT" : "TRIGGER";
    }
}
