package com.ourmagic.magic.spell.runtime;

import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.item.StaffItem;
import com.ourmagic.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Phase 3 casting-language layer: shared caster sigils, wand flourishes and
 * larger ritual/cinematic accents. It intentionally sits above individual
 * payload VFX so new spells inherit a coherent visual language automatically.
 */
public final class SpellCastVfx {
    private SpellCastVfx() {
    }

    public static void onSuccessfulCast(SpellContext context) {
        if (!(context.level() instanceof ServerLevel level) || context.castIndex() != 0) {
            return;
        }

        List<Theme> themes = themesFor(context.spell().key());
        Theme theme = themes.get(0);
        ParticleOptions primary = theme.primary();
        Vec3 feet = context.player().position().add(0.0D, 0.055D, 0.0D);
        Vec3 focus = focusOrigin(context);

        // Immediate wand focus flare.
        for (int i = 0; i < themes.size(); i++) {
            Theme element = themes.get(i);
            wandFocus(level, focus, context.selfShape() ? new Vec3(0, 1, 0) : context.player().getLookAngle(), element.primary(), element.accent(), 0.23D + i * 0.09D);
        }

        // Three brief frames make the casting circle feel animated without
        // creating a long-lived server object.
        for (int frame = 0; frame < 3; frame++) {
            int current = frame;
            DelayedSpellCasts.schedule(level, frame * 2, () -> {
                double radius = 0.78D + current * 0.12D;
                double phase = current * (Math.PI / 10.0D);
                castingSigil(level, feet, themes.get(current % themes.size()).primary(), themes.get((current + 1) % themes.size()).accent(), radius, phase, current == 0);
                if (themes.size() > 1) {
                    for (int i = 0; i < themes.size(); i++) {
                        ring(level, feet.add(0, 0.035D, 0), themes.get(i).primary(), radius * (0.82D + i * 0.13D), 12, phase + i * Math.PI / 3);
                    }
                }
            });
        }

        if (isCinematic(context.spell().key())) {
            cinematicCasterBurst(level, feet, focus, theme, context.spell().key());
        }
    }

    public static void summonRitual(SpellContext context, Vec3 center, double radius) {
        if (!(context.level() instanceof ServerLevel level)) {
            return;
        }
        ParticleOptions primary = themeFor(context.spell().key()).primary();
        for (int frame = 0; frame < 5; frame++) {
            int current = frame;
            DelayedSpellCasts.schedule(level, current * 2, () -> {
                double pulse = radius * (0.78D + current * 0.055D);
                castingSigil(level, center.add(0.0D, 0.045D, 0.0D), primary, ModParticles.RUNE_GLYPH.get(), pulse, current * 0.22D, true);
                verticalPillars(level, center, primary, radius, 6, 0.25D + current * 0.08D);
            });
        }
        level.sendParticles(ModParticles.RUNE_GLYPH.get(), center.x, center.y + 0.08D, center.z, 20, radius * 0.35D, 0.05D, radius * 0.35D, 0.0D);
    }

    public static void explosionRitualImpact(SpellContext context, Vec3 center, double radius) {
        if (!(context.level() instanceof ServerLevel level)) {
            return;
        }
        for (int frame = 0; frame < 4; frame++) {
            int current = frame;
            DelayedSpellCasts.schedule(level, current, () -> {
                double r = Math.max(0.7D, radius * (0.45D + current * 0.24D));
                ring(level, center.add(0.0D, 0.06D, 0.0D), ModParticles.FIRE_EMBER.get(), r, 22 + current * 4, current * 0.18D);
                if (current < 3) {
                    ring(level, center.add(0.0D, 0.10D, 0.0D), ModParticles.ARCANE_SPARK.get(), r * 0.72D, 14 + current * 3, -current * 0.22D);
                }
            });
        }
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y + 0.25D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    public static void lightningConvergence(SpellContext context, Vec3 target) {
        if (!(context.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 sky = target.add(0.0D, 5.5D, 0.0D);
        for (int i = 0; i < 8; i++) {
            double angle = (Math.PI * 2.0D * i) / 8.0D;
            Vec3 outer = sky.add(Math.cos(angle) * 2.25D, (i % 2) * 0.45D, Math.sin(angle) * 2.25D);
            line(level, outer, sky, ModParticles.STORM_ARC.get(), 7);
        }
        ring(level, sky, ModParticles.STORM_ARC.get(), 1.2D, 24, 0.0D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sky.x, sky.y, sky.z, 22, 0.45D, 0.25D, 0.45D, 0.04D);
    }

    public static void fireballLaunchCircle(SpellContext context, Vec3 center, Vec3 direction) {
        if (!(context.level() instanceof ServerLevel level)) {
            return;
        }
        wandFocus(level, center, direction, ModParticles.FIRE_EMBER.get(), ParticleTypes.FLAME, 0.42D);
        level.sendParticles(ModParticles.RUNE_GLYPH.get(), center.x, center.y, center.z, 9, 0.08D, 0.08D, 0.08D, 0.0D);
    }

    private static void cinematicCasterBurst(ServerLevel level, Vec3 feet, Vec3 focus, Theme theme, String spellKey) {
        double radius = spellKey.contains("sanctuary") || spellKey.contains("summon") ? 1.55D : 1.15D;
        ring(level, feet, theme.primary(), radius, 30, 0.0D);
        ring(level, feet.add(0.0D, 0.04D, 0.0D), ModParticles.RUNE_GLYPH.get(), radius * 0.68D, 22, Math.PI / 8.0D);
        level.sendParticles(theme.accent(), focus.x, focus.y, focus.z, 12, 0.16D, 0.16D, 0.16D, 0.01D);
    }

    private static void castingSigil(ServerLevel level, Vec3 center, ParticleOptions primary, ParticleOptions accent,
                                     double radius, double phase, boolean spokes) {
        ring(level, center, primary, radius, 28, phase);
        ring(level, center.add(0.0D, 0.018D, 0.0D), accent, radius * 0.58D, 20, -phase * 1.4D);

        // Hexagram-like geometry made from particle line segments on the X/Z plane.
        Vec3[] outer = new Vec3[6];
        for (int i = 0; i < 6; i++) {
            double angle = phase + (Math.PI * 2.0D * i / 6.0D);
            outer[i] = center.add(Math.cos(angle) * radius * 0.82D, 0.02D, Math.sin(angle) * radius * 0.82D);
        }
        for (int i = 0; i < 6; i++) {
            line(level, outer[i], outer[(i + 2) % 6], accent, 5);
        }

        if (spokes) {
            for (int i = 0; i < 4; i++) {
                double angle = phase + Math.PI * 0.5D * i;
                Vec3 end = center.add(Math.cos(angle) * radius * 0.92D, 0.02D, Math.sin(angle) * radius * 0.92D);
                line(level, center.add(0.0D, 0.02D, 0.0D), end, primary, 6);
            }
        }
    }

    private static void wandFocus(ServerLevel level, Vec3 center, Vec3 direction, ParticleOptions primary, ParticleOptions accent, double radius) {
        Vec3 forward = direction.lengthSqr() < 0.001D ? new Vec3(0.0D, 0.0D, 1.0D) : direction.normalize();
        Vec3 worldUp = Math.abs(forward.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = forward.cross(worldUp).normalize();
        Vec3 up = right.cross(forward).normalize();
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2.0D * i / 16.0D;
            Vec3 at = center.add(right.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
            level.sendParticles(i % 3 == 0 ? accent : primary, at.x, at.y, at.z, 1, 0.008D, 0.008D, 0.008D, 0.0D);
        }
        level.sendParticles(primary, center.x, center.y, center.z, 5, 0.06D, 0.06D, 0.06D, 0.0D);
    }

    private static void verticalPillars(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int count, double height) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / count;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(particle, x, center.y + height, z, 2, 0.02D, height * 0.5D, 0.02D, 0.01D);
        }
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int count, double phase) {
        for (int i = 0; i < count; i++) {
            double angle = phase + Math.PI * 2.0D * i / count;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(particle, x, center.y, z, 1, 0.0D, 0.008D, 0.0D, 0.0D);
        }
    }

    private static void line(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle, int steps) {
        Vec3 delta = end.subtract(start);
        int safeSteps = Math.max(2, steps);
        for (int i = 0; i <= safeSteps; i++) {
            Vec3 at = start.add(delta.scale(i / (double) safeSteps));
            level.sendParticles(particle, at.x, at.y, at.z, 1, 0.006D, 0.006D, 0.006D, 0.0D);
        }
    }

    // Visual origin only; targeting and collision continue to use the original raycast.
    public static Vec3 focusOrigin(SpellContext context) {
        Vec3 eye = context.player().getEyePosition();
        Vec3 look = context.player().getLookAngle();
        boolean staff = context.wand().getItem() instanceof StaffItem;
        if (staff && context.selfShape()) {
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
            return eye.add(flat.scale(0.65D)).add(0, 0.35D, 0);
        }
        return eye.add(look.scale(staff ? 1.25D : 0.78D)).add(0, -0.12D, 0);
    }

    // Translate generic magical accents, leaving physical debris and explicit
    // elemental effects alone. Existing registered particles pass through.
    public static ParticleOptions themedParticle(String key, ParticleOptions original) {
        if (original == ParticleTypes.ENCHANT || original == ParticleTypes.WITCH
                || original == ParticleTypes.END_ROD || original == ParticleTypes.PORTAL
                || original == ParticleTypes.REVERSE_PORTAL || original == ParticleTypes.POOF) {
            return themeFor(key).primary();
        }
        if (original == ParticleTypes.HEART || original == ParticleTypes.HAPPY_VILLAGER) return ModParticles.LIFE_BLOOM.get();
        if (original == ParticleTypes.SNOWFLAKE) return ModParticles.FROST_SHARD.get();
        if (original == ParticleTypes.FLAME || original == ParticleTypes.LAVA) return ModParticles.FIRE_EMBER.get();
        if (original == ParticleTypes.ELECTRIC_SPARK) return ModParticles.STORM_ARC.get();
        if (original == ParticleTypes.BUBBLE || original == ParticleTypes.BUBBLE_POP || original == ParticleTypes.SPLASH) return ModParticles.WATER_GLINT.get();
        return original;
    }

    private static boolean isCinematic(String spellKey) {
        List<String> payloads = SpellRegistry.payloadParts(spellKey);
        return payloads.stream().anyMatch(payload -> switch (payload) {
            case "lightning", "fireball", "explode", "sanctuary", "summon", "summon_random", "summon_undead",
                    "summon_beast", "summon_guardian", "summon_arcane", "summon_swarm", "warp", "scry" -> true;
            default -> false;
        });
    }

    private static Theme themeFor(String spellKey) {
        return themesFor(spellKey).get(0);
    }

    private static List<Theme> themesFor(String spellKey) {
        List<Theme> themes = SpellRegistry.payloadParts(spellKey).stream()
                .filter(p -> !p.equals("world_effect") && !p.equals("echo") && !p.equals("rune"))
                .map(SpellCastVfx::themeForPayload).distinct().toList();
        return themes.isEmpty() ? List.of(Theme.ARCANE) : themes;
    }

    private static Theme themeForPayload(String payload) {
            if (payload.contains("fire") || payload.equals("explode")) {
                return Theme.FIRE;
            }
            if (payload.equals("water") || payload.equals("bubble") || payload.equals("air_bubble") || payload.equals("frost") || payload.equals("freeze")) {
                return payload.equals("frost") || payload.equals("freeze") ? Theme.FROST : Theme.WATER;
            }
            if (payload.equals("push") || payload.equals("levitate") || payload.equals("fallguard") || payload.equals("agility")) {
                return Theme.WIND;
            }
            if (payload.equals("sand") || payload.equals("gravity") || payload.equals("fortify") || payload.equals("transmute") || payload.equals("gather")) {
                return Theme.EARTH;
            }
            if (payload.equals("lightning") || payload.equals("overload")) {
                return Theme.STORM;
            }
            if (payload.equals("heal") || payload.equals("regenerate") || payload.equals("life_ward") || payload.equals("fertility") || payload.equals("grow")) {
                return Theme.LIFE;
            }
            if (payload.equals("sanctuary") || payload.equals("cleanse") || payload.equals("light") || payload.equals("reveal")) {
                return Theme.HOLY;
            }
            if (payload.equals("curse") || payload.equals("hex") || payload.equals("manaburn") || payload.equals("mana_drain") || payload.equals("blind") || payload.equals("dark") || payload.equals("weakening")) {
                return Theme.DARK;
            }
            if (payload.equals("lifedrain")) {
                return Theme.BLOOD;
            }
        return Theme.ARCANE;
    }

    private enum Theme {
        ARCANE(ModParticles.ARCANE_SPARK.get(), ModParticles.RUNE_GLYPH.get()),
        FIRE(ModParticles.FIRE_EMBER.get(), ModParticles.FIRE_EMBER.get()),
        WATER(ModParticles.WATER_GLINT.get(), ModParticles.WATER_GLINT.get()),
        FROST(ModParticles.FROST_SHARD.get(), ModParticles.FROST_SHARD.get()),
        WIND(ModParticles.WIND_WISP.get(), ModParticles.WIND_WISP.get()),
        EARTH(ModParticles.EARTH_MOTE.get(), ModParticles.EARTH_MOTE.get()),
        STORM(ModParticles.STORM_ARC.get(), ModParticles.STORM_ARC.get()),
        LIFE(ModParticles.LIFE_BLOOM.get(), ModParticles.HOLY_MOTE.get()),
        HOLY(ModParticles.HOLY_MOTE.get(), ModParticles.RUNE_GLYPH.get()),
        DARK(ModParticles.DARK_WISP.get(), ModParticles.DARK_WISP.get()),
        BLOOD(ModParticles.BLOOD_DROP.get(), ModParticles.DARK_WISP.get());

        private final ParticleOptions primary;
        private final ParticleOptions accent;

        Theme(ParticleOptions primary, ParticleOptions accent) {
            this.primary = primary;
            this.accent = accent;
        }

        ParticleOptions primary() {
            return primary;
        }

        ParticleOptions accent() {
            return accent;
        }
    }
}
