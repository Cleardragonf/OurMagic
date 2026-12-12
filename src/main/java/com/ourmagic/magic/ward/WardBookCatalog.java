package com.ourmagic.magic.ward;

import com.ourmagic.magic.SpellRegistry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Data source for the in-game Ward Book. Kept in common code so the catalog follows the registry. */
public final class WardBookCatalog {
    private static final Map<String, String> DESCRIPTIONS = descriptions();
    private static final Set<String> ALLY_DEFAULT = Set.of(
            "agility", "blastguard", "cleanse", "fallguard", "fireguard", "fortify", "heal",
            "life_ward", "mana_shield", "regenerate", "sanctuary"
    );
    private static final Set<String> PLAYER_DEFAULT = Set.of("mana_drain");

    private WardBookCatalog() {
    }

    public static List<Entry> entries() {
        return SpellRegistry.wardCompatiblePayloadKeys().stream().map(WardBookCatalog::entry).toList();
    }

    public static Entry entry(String payload) {
        String recipe = "ward+" + payload + "@ward_any";
        boolean environmental = WardRules.isEnvironmentalPayload(payload);
        boolean scalable = WorldWards.isScalableWardRecipe(recipe);
        return new Entry(
                payload,
                titleCase(payload),
                environmental ? "ENVIRONMENT" : "TRIGGER",
                targetHint(payload, environmental),
                DESCRIPTIONS.getOrDefault(payload, "Applies the " + titleCase(payload) + " spell effect when this ward activates."),
                scalingHint(payload, scalable),
                WorldWards.wardManaTypesForCatalog(payload),
                WorldWards.baseWardPassiveCostText(payload),
                WorldWards.baseWardActiveCostText(payload),
                scalable
        );
    }

    private static String targetHint(String payload, boolean environmental) {
        if (environmental) {
            return "Territory / Any";
        }
        if (ALLY_DEFAULT.contains(payload)) {
            return "Allies (recommended)";
        }
        if (PLAYER_DEFAULT.contains(payload)) {
            return "Players (recommended)";
        }
        return "Hostile / chosen target rule";
    }

    private static String scalingHint(String payload, boolean scalable) {
        if (!scalable) {
            return "Binary effect: remains Lv.1.";
        }
        return switch (payload) {
            case "alarm" -> "Higher levels improve response throughput; mana cost continues increasing.";
            case "fertility", "grow", "freeze", "thaw", "light", "dark", "anti_fire", "anti_water", "anti_decay", "weather" ->
                    "Higher levels process more territory work while mana cost rises every level.";
            case "mana_drain" -> "Higher levels drain more mana per activation and increase mana cost.";
            case "sanctuary" -> "Higher levels strengthen sanctuary healing/defense and increase mana cost.";
            case "weakening", "stasis", "temporal", "lockdown" -> "Higher levels strengthen/accelerate the control effect and increase mana cost.";
            default -> "Uncapped: spell power grows with diminishing returns; mana cost rises every level.";
        };
    }

    private static String titleCase(String key) {
        StringBuilder out = new StringBuilder();
        for (String part : key.split("_")) {
            if (part.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(part.substring(0, 1).toUpperCase(Locale.ROOT)).append(part.substring(1));
        }
        return out.toString();
    }

    private static Map<String, String> descriptions() {
        Map<String, String> d = new LinkedHashMap<>();
        d.put("agility", "Grants the ward's chosen targets improved mobility when they are inside the protected territory.");
        d.put("anchor", "Anchors selected targets against displacement-style magic and movement effects when triggered.");
        d.put("alarm", "Alerts the Ward Core owner when a matching target enters or activates the protected territory.");
        d.put("anti_decay", "Preserves vulnerable terrain such as leaves and farmland, resisting normal environmental decay inside the territory.");
        d.put("anti_explosion", "Blocks protected explosions from damaging the warded territory. This is a binary protection and stays Lv.1.");
        d.put("anti_fire", "Continuously removes fire and converts exposed lava encountered by the environmental ward scan.");
        d.put("anti_grief", "Prevents unauthorized block interaction/destruction governed by the Ward Core's ownership and target rules.");
        d.put("anti_magic", "Suppresses hostile or unauthorized magic inside the protected territory.");
        d.put("anti_projectile", "Stops incoming projectiles that the ward considers hostile to the protected territory.");
        d.put("anti_summon", "Prevents summon effects from creating entities inside the warded territory.");
        d.put("anti_teleport", "Rejects teleportation into, out of, or through protected ward space where the ward rule applies.");
        d.put("anti_water", "Continuously clears water and waterlogged states encountered inside the protected territory.");
        d.put("air", "Keeps living entities supplied with breathable air while they remain inside the warded territory.");
        d.put("air_bubble", "Creates a sealed ward shell once, displaces water from the interior, and maintains a stable breathable air pocket while the Ward Core remains powered.");
        d.put("arrow", "Fires the Arrow spell at matching targets when the trigger ward activates.");
        d.put("bind", "Binds matching targets when they activate the ward, restricting their movement.");
        d.put("blast", "Releases a physical blast against matching targets when the ward activates.");
        d.put("blastguard", "Applies Blastguard to protected/allied targets when the ward trigger fires.");
        d.put("blind", "Blinds matching targets when they activate the ward.");
        d.put("camouflage", "Hides all entities inside the Ward territory from outside viewers. Blocks are owner-selected: bind a Ward Tuner, right-click air to switch to CAMOUFLAGE SELECT mode, then click any block inside the territory to toggle whether that block is hidden outside. Connected Ward Stone and Magic Battery multiblocks are treated as one machine, so any member toggles the whole multiblock.");
        d.put("charm", "Applies the Charm spell to matching targets when they activate the ward.");
        d.put("cleanse", "Cleanses harmful magical/status effects from matching protected targets.");
        d.put("curse", "Applies a Curse effect to matching intruders when the ward activates.");
        d.put("dark", "Maintains darkness/blindness effects inside the territory according to the ward's environmental behavior.");
        d.put("disarm", "Attempts to disarm matching targets when they trigger the ward.");
        d.put("dispel", "Dispels/nullifies active magic and hostile magical effects within the ward's protected space.");
        d.put("entry_filter", "Acts as an entry gate: matching targets are ejected when they enter the protected territory.");
        d.put("fallguard", "Applies fall protection to matching protected targets.");
        d.put("fertility", "Accelerates valid bonemeal-style growth throughout the territory as ward level increases.");
        d.put("fire", "Applies the Fire spell to matching targets when the trigger ward activates.");
        d.put("fireball", "Launches a Fireball spell at matching targets when the ward activates.");
        d.put("fireguard", "Applies fire protection to matching protected targets.");
        d.put("fortify", "Applies Fortify to matching protected targets, improving their defensive utility.");
        d.put("freeze", "Freezes water and removes fire encountered by the territory's environmental scan.");
        d.put("gravity", "Applies the Gravity spell to matching targets when the ward activates.");
        d.put("grow", "Performs accelerated growth attempts on valid growable blocks inside the protected territory.");
        d.put("heal", "Casts Heal on matching protected targets when the ward activates.");
        d.put("hex", "Applies the Hex spell to matching targets when the ward activates.");
        d.put("item_guard", "Protects dropped/placed items governed by the ward ownership rules from unauthorized interaction.");
        d.put("levitate", "Applies Levitate to matching targets when the ward activates.");
        d.put("life_ward", "Applies the Life Ward defensive spell to matching protected targets.");
        d.put("lifedrain", "Drains life from matching targets when the trigger ward activates.");
        d.put("light", "Illuminates only players inside the protected territory without leaking block light outside; also suppresses light-sensitive monster spawning, affects hostile undead, and supports growth behavior.");
        d.put("lightning", "Strikes matching targets with Lightning when the ward activates.");
        d.put("lockdown", "Tracks matching intruders and continually restricts their movement while they remain inside the territory.");
        d.put("mana_drain", "Drains mana from matching player targets while they remain inside the protected territory.");
        d.put("mana_shield", "Applies Mana Shield to matching protected targets when triggered.");
        d.put("manaburn", "Applies Mana Burn to matching targets when the ward activates.");
        d.put("missile", "Launches the Missile spell at matching targets. Higher ward levels increase the underlying ward spell power.");
        d.put("nullify", "Applies Nullify to matching targets, suppressing applicable magical effects.");
        d.put("overload", "Applies the Overload spell to matching targets when the ward activates.");
        d.put("push", "Pushes matching targets when they activate the ward.");
        d.put("regenerate", "Applies Regeneration to matching protected targets.");
        d.put("reflect", "Applies the Reflect spell to matching protected targets. Its binary behavior remains Lv.1 where no stronger result exists.");
        d.put("reflect_projectile", "Reflects incoming projectiles away from the protected ward space.");
        d.put("reveal", "Removes invisibility and reveals entities in the protected territory.");
        d.put("sanctuary", "Heals allied players while weakening/ejecting hostile monsters from the protected territory.");
        d.put("silence", "Silences matching targets when the ward activates.");
        d.put("stasis", "Applies heavy movement and digging slowdown to entities governed by the ward while they remain inside.");
        d.put("storage_lock", "Locks protected storage interactions against unauthorized users under the Ward Core's access rules.");
        d.put("stun", "Stuns matching targets when the trigger ward activates.");
        d.put("temporal", "Applies accelerated movement/digging behavior within the protected territory; higher levels strengthen the effect where safe.");
        d.put("thaw", "Melts ice/snow encountered by the environmental scan and restores water where appropriate.");
        d.put("weakening", "Applies weakness and slowdown to matching targets; higher levels strengthen the control effect.");
        d.put("weather", "Protects the territory from selected weather-side environmental changes such as snow accumulation.");
        return Map.copyOf(d);
    }

    public record Entry(String key, String name, String category, String targetHint, String description,
                        String scaling, String magicType, String basePassiveCost, String baseActiveCost,
                        boolean scalable) {
    }
}
