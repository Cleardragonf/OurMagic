package com.ourmagic.magic.spell.runtime;

import com.ourmagic.registry.ModParticles;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class SpellVfx {
    public static final DustParticleOptions ARCANE_PRIMARY = new DustParticleOptions(new Vector3f(0.62F, 0.16F, 1.0F), 1.15F);
    public static final DustParticleOptions ARCANE_SECONDARY = new DustParticleOptions(new Vector3f(0.23F, 0.66F, 1.0F), 0.9F);
    public static final DustParticleOptions FIRE_GLOW = new DustParticleOptions(new Vector3f(1.0F, 0.48F, 0.06F), 1.0F);
    public static final DustParticleOptions WATER_GLOW = new DustParticleOptions(new Vector3f(0.20F, 0.72F, 1.0F), 0.95F);
    public static final DustParticleOptions WIND_GLOW = new DustParticleOptions(new Vector3f(0.92F, 0.96F, 1.0F), 0.85F);
    public static final DustParticleOptions STORM_GLOW = new DustParticleOptions(new Vector3f(0.58F, 0.83F, 1.0F), 1.0F);
    public static final BlockParticleOption EARTH_STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
    public static final BlockParticleOption EARTH_DIRT = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());

    private SpellVfx() {
    }

    public static void fireBeam(SpellContext context, Vec3 start, Vec3 end) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }

        spiralBeam(level, start, end, ModParticles.FIRE_EMBER.get(), ModParticles.FIRE_EMBER.get(), 0.15D, 2.25D, 0.0D, true);
        line(level, start, end, ParticleTypes.SMOKE, Math.max(6, scaledSteps(start, end)), 0.025D, 0.0D, 3);
    }

    public static void fireImpact(SpellContext context, Vec3 center, double scale) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }

        int flameCount = (int) Math.round(18 * scale);
        int emberCount = (int) Math.round(10 * scale);
        level.sendParticles(ModParticles.FIRE_EMBER.get(), center.x, center.y, center.z, flameCount, 0.45D * scale, 0.22D * scale, 0.45D * scale, 0.045D);
        level.sendParticles(ModParticles.FIRE_EMBER.get(), center.x, center.y, center.z, flameCount, 0.28D * scale, 0.18D * scale, 0.28D * scale, 0.02D);
        level.sendParticles(ModParticles.FIRE_EMBER.get(), center.x, center.y - 0.18D, center.z, emberCount, 0.24D * scale, 0.10D * scale, 0.24D * scale, 0.03D);
        ring(level, center, ModParticles.FIRE_EMBER.get(), Math.max(0.45D, 0.75D * scale), 18, 0.02D, 0.01D);
    }

    public static void fireCharge(SpellContext context, Vec3 center) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        level.sendParticles(ModParticles.FIRE_EMBER.get(), center.x, center.y, center.z, 9, 0.12D, 0.12D, 0.12D, 0.02D);
        level.sendParticles(ModParticles.FIRE_EMBER.get(), center.x, center.y, center.z, 6, 0.10D, 0.10D, 0.10D, 0.01D);
        level.sendParticles(ModParticles.FIRE_EMBER.get(), center.x, center.y, center.z, 4, 0.08D, 0.08D, 0.08D, 0.02D);
    }

    public static void waterBlessing(SpellContext context, Vec3 center, double radius) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }

        ring(level, center, ModParticles.WATER_GLINT.get(), radius, 28, 0.05D, 0.0D);
        ring(level, center.add(0.0D, 0.18D, 0.0D), ModParticles.WATER_GLINT.get(), Math.max(0.35D, radius - 0.08D), 20, 0.0D, 0.0D);
        level.sendParticles(ModParticles.WATER_GLINT.get(), center.x, center.y + 0.52D, center.z, 24, radius * 0.48D, 0.35D, radius * 0.48D, 0.035D);
        level.sendParticles(ModParticles.WATER_GLINT.get(), center.x, center.y + 0.25D, center.z, 18, radius * 0.38D, 0.15D, radius * 0.38D, 0.05D);
        level.sendParticles(ModParticles.WATER_GLINT.get(), center.x, center.y + 0.35D, center.z, 16, radius * 0.24D, 0.24D, radius * 0.24D, 0.0D);
    }

    public static void windPush(SpellContext context, Vec3 start, Vec3 end, Vec3 impactCenter) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }

        spiralBeam(level, start, end, ModParticles.WIND_WISP.get(), ModParticles.WIND_WISP.get(), 0.18D, 2.8D, Math.PI / 2.0D, false);
        line(level, start, end, ModParticles.WIND_WISP.get(), Math.max(5, scaledSteps(start, end) / 2), 0.03D, 0.0D, 2);
        ring(level, impactCenter, ModParticles.WIND_WISP.get(), 1.0D, 22, 0.02D, 0.01D);
        ring(level, impactCenter.add(0.0D, 0.18D, 0.0D), ModParticles.WIND_WISP.get(), 0.72D, 16, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, impactCenter.x, impactCenter.y + 0.15D, impactCenter.z, 2, 0.28D, 0.12D, 0.28D, 0.0D);
    }

    public static void earthFortify(SpellContext context, Vec3 center, double radius) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }

        ring(level, center, ModParticles.EARTH_MOTE.get(), radius, 24, -0.16D, 0.02D);
        ring(level, center.add(0.0D, 0.16D, 0.0D), EARTH_DIRT, Math.max(0.4D, radius - 0.1D), 18, 0.0D, 0.02D);
        level.sendParticles(ModParticles.EARTH_MOTE.get(), center.x, center.y + 0.1D, center.z, 16, radius * 0.3D, 0.18D, radius * 0.3D, 0.0D);
        level.sendParticles(EARTH_STONE, center.x, center.y - 0.1D, center.z, 26, radius * 0.35D, 0.20D, radius * 0.35D, 0.05D);
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y + 0.32D, center.z, 12, radius * 0.2D, 0.35D, radius * 0.2D, 0.01D);
    }

    public static void stormStrike(SpellContext context, Vec3 start, Vec3 end, double scale) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }

        zigzag(level, context.player().getRandom(), start, end, ModParticles.STORM_ARC.get(), ModParticles.STORM_ARC.get(), 0.35D * scale, 7);
        line(level, start, end, ParticleTypes.END_ROD, Math.max(5, scaledSteps(start, end) / 2), 0.01D, 0.0D, 2);
        level.sendParticles(ParticleTypes.FLASH, end.x, end.y + 0.15D, end.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ModParticles.STORM_ARC.get(), end.x, end.y + 0.25D, end.z, 30, 0.65D * scale, 0.45D * scale, 0.65D * scale, 0.09D);
        level.sendParticles(ModParticles.STORM_ARC.get(), end.x, end.y + 0.2D, end.z, 18, 0.42D * scale, 0.3D * scale, 0.42D * scale, 0.01D);
    }

    public static void arcaneCharge(SpellContext context, Vec3 center) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), center.x, center.y, center.z, 10, 0.12D, 0.12D, 0.12D, 0.0D);
        level.sendParticles(ModParticles.RUNE_GLYPH.get(), center.x, center.y, center.z, 10, 0.15D, 0.15D, 0.15D, 0.02D);
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), center.x, center.y, center.z, 3, 0.10D, 0.10D, 0.10D, 0.0D);
    }

    public static void arcaneMissileTrail(ServerLevel level, Vec3 position, Vec3 delta) {
        Vec3 direction = delta.lengthSqr() < 0.001D ? new Vec3(0.0D, 1.0D, 0.0D) : delta.normalize();
        for (int i = 0; i < 5; i++) {
            Vec3 at = position.subtract(direction.scale(i * 0.15D));
            level.sendParticles(ModParticles.ARCANE_SPARK.get(), at.x, at.y, at.z, 1, 0.025D, 0.025D, 0.025D, 0.0D);
            if (i % 2 == 0) {
                level.sendParticles(ARCANE_SECONDARY, at.x, at.y, at.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), position.x, position.y, position.z, 1, 0.015D, 0.015D, 0.015D, 0.0D);
        level.sendParticles(ModParticles.RUNE_GLYPH.get(), position.x, position.y, position.z, 1, 0.015D, 0.015D, 0.015D, 0.0D);
    }

    public static void arcaneImpact(SpellContext context, Vec3 center, double scale) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), center.x, center.y, center.z, (int) Math.round(18 * scale), 0.34D * scale, 0.30D * scale, 0.34D * scale, 0.02D);
        level.sendParticles(ARCANE_SECONDARY, center.x, center.y, center.z, (int) Math.round(10 * scale), 0.28D * scale, 0.24D * scale, 0.28D * scale, 0.01D);
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), center.x, center.y, center.z, (int) Math.round(12 * scale), 0.28D * scale, 0.22D * scale, 0.28D * scale, 0.04D);
        ring(level, center, ModParticles.RUNE_GLYPH.get(), Math.max(0.38D, 0.65D * scale), 16, 0.02D, 0.0D);
    }

    public static void arcaneRunePlaced(SpellContext context, Vec3 center) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        ring(level, center, ModParticles.RUNE_GLYPH.get(), 0.85D, 26, 0.02D, 0.0D);
        ring(level, center.add(0.0D, 0.02D, 0.0D), ModParticles.RUNE_GLYPH.get(), 0.60D, 20, 0.0D, 0.0D);
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), center.x, center.y + 0.02D, center.z, 14, 0.25D, 0.05D, 0.25D, 0.01D);
    }

    public static void arcaneRunePulse(SpellContext context, Vec3 center, double radius) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        ring(level, center, ModParticles.RUNE_GLYPH.get(), radius, 18, 0.02D, 0.0D);
        ring(level, center, ModParticles.RUNE_GLYPH.get(), Math.max(0.2D, radius - 0.15D), 14, 0.05D, 0.0D);
    }

    public static void arcaneRuneTrigger(SpellContext context, Vec3 center) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y + 0.12D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), center.x, center.y + 0.05D, center.z, 24, 0.65D, 0.20D, 0.65D, 0.02D);
        level.sendParticles(ModParticles.RUNE_GLYPH.get(), center.x, center.y + 0.05D, center.z, 30, 0.7D, 0.15D, 0.7D, 0.04D);
        level.sendParticles(ModParticles.ARCANE_SPARK.get(), center.x, center.y + 0.05D, center.z, 10, 0.25D, 0.08D, 0.25D, 0.01D);
    }


    public static void lifeBlessing(SpellContext context, Vec3 center, double radius) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        ring(level, center, ModParticles.LIFE_BLOOM.get(), radius, 22, 0.02D, 0.0D);
        level.sendParticles(ModParticles.LIFE_BLOOM.get(), center.x, center.y + 0.15D, center.z, 18, radius * 0.35D, 0.22D, radius * 0.35D, 0.01D);
        level.sendParticles(ModParticles.HOLY_MOTE.get(), center.x, center.y + 0.3D, center.z, 10, radius * 0.22D, 0.20D, radius * 0.22D, 0.0D);
    }

    public static void holySanctuary(SpellContext context, Vec3 center, double radius) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        holySanctuary(level, center, radius);
    }

    public static void holySanctuary(ServerLevel level, Vec3 center, double radius) {
        ring(level, center, ModParticles.HOLY_MOTE.get(), radius, 34, 0.18D, 0.0D);
        ring(level, center, ModParticles.RUNE_GLYPH.get(), Math.max(0.5D, radius - 0.35D), 26, 0.04D, 0.0D);
        level.sendParticles(ModParticles.HOLY_MOTE.get(), center.x, center.y + 0.28D, center.z, 22, radius * 0.35D, 0.15D, radius * 0.35D, 0.01D);
    }

    public static void darkCurse(SpellContext context, Vec3 start, Vec3 end, Vec3 center) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        spiralBeam(level, start, end, ModParticles.DARK_WISP.get(), ModParticles.DARK_WISP.get(), 0.14D, 2.0D, Math.PI / 3.0D, false);
        level.sendParticles(ModParticles.DARK_WISP.get(), center.x, center.y, center.z, 18, 0.32D, 0.25D, 0.32D, 0.01D);
        level.sendParticles(ModParticles.DARK_WISP.get(), center.x, center.y, center.z, 12, 0.22D, 0.18D, 0.22D, 0.03D);
    }

    public static void bloodDrain(SpellContext context, Vec3 start, Vec3 end, Vec3 victimCenter, Vec3 casterCenter) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        spiralBeam(level, start, end, ModParticles.BLOOD_DROP.get(), ModParticles.DARK_WISP.get(), 0.10D, 2.8D, 0.0D, true);
        level.sendParticles(ModParticles.BLOOD_DROP.get(), victimCenter.x, victimCenter.y, victimCenter.z, 14, 0.24D, 0.22D, 0.24D, 0.01D);
        level.sendParticles(ModParticles.HOLY_MOTE.get(), casterCenter.x, casterCenter.y, casterCenter.z, 6, 0.18D, 0.18D, 0.18D, 0.0D);
    }

    public static void frostBurst(SpellContext context, Vec3 center, double radius) {
        ServerLevel level = asServer(context);
        if (level == null) {
            return;
        }
        ring(level, center, ModParticles.FROST_SHARD.get(), radius, 24, 0.03D, 0.0D);
        level.sendParticles(ModParticles.FROST_SHARD.get(), center.x, center.y + 0.12D, center.z, 20, radius * 0.3D, 0.25D, radius * 0.3D, 0.01D);
        level.sendParticles(ModParticles.FROST_SHARD.get(), center.x, center.y + 0.08D, center.z, 18, radius * 0.25D, 0.20D, radius * 0.25D, 0.02D);
    }

    private static ServerLevel asServer(SpellContext context) {
        return context.level() instanceof ServerLevel serverLevel ? serverLevel : null;
    }

    private static int scaledSteps(Vec3 start, Vec3 end) {
        return Math.min(96, Math.max(8, (int) Math.ceil(start.distanceTo(end) * 5.0D)));
    }

    private static void line(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions particle, int steps, double spread, double speed, int skip) {
        Vec3 delta = end.subtract(start);
        for (int i = 0; i <= steps; i++) {
            if (skip > 1 && i % skip != 0) {
                continue;
            }
            Vec3 at = start.add(delta.scale(i / (double) steps));
            level.sendParticles(particle, at.x, at.y, at.z, 1, spread, spread, spread, speed);
        }
    }

    private static void spiralBeam(ServerLevel level, Vec3 start, Vec3 end, ParticleOptions core, ParticleOptions spiral, double radius, double turns, double phase, boolean emitCore) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length < 0.0001D) {
            level.sendParticles(core, start.x, start.y, start.z, 1, 0.01D, 0.01D, 0.01D, 0.0D);
            return;
        }
        Vec3 direction = delta.normalize();
        Vec3 up = Math.abs(direction.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 sideA = direction.cross(up).normalize();
        Vec3 sideB = direction.cross(sideA).normalize();
        int samples = Math.min(120, Math.max(10, (int) Math.ceil(length * 6.0D)));
        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;
            Vec3 center = start.add(delta.scale(t));
            if (emitCore && (i % 2 == 0)) {
                level.sendParticles(core, center.x, center.y, center.z, 1, 0.012D, 0.012D, 0.012D, 0.0D);
            }
            double angle = phase + (Math.PI * 2.0D * turns * t);
            Vec3 offset = sideA.scale(Math.cos(angle) * radius).add(sideB.scale(Math.sin(angle) * radius));
            Vec3 outer = center.add(offset);
            level.sendParticles(spiral, outer.x, outer.y, outer.z, 1, 0.01D, 0.01D, 0.01D, 0.0D);
        }
    }

    private static void zigzag(ServerLevel level, RandomSource random, Vec3 start, Vec3 end, ParticleOptions main, ParticleOptions accent, double amplitude, int segments) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length < 0.001D) {
            level.sendParticles(main, start.x, start.y, start.z, 1, 0.01D, 0.01D, 0.01D, 0.0D);
            return;
        }
        Vec3 direction = delta.normalize();
        Vec3 up = Math.abs(direction.y) > 0.85D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 sideA = direction.cross(up).normalize();
        Vec3 sideB = direction.cross(sideA).normalize();

        Vec3 previous = start;
        for (int i = 1; i <= segments; i++) {
            double t = i / (double) segments;
            Vec3 base = start.add(delta.scale(t));
            double taper = 1.0D - Math.abs((t - 0.5D) * 1.6D);
            double offA = (random.nextDouble() - 0.5D) * 2.0D * amplitude * taper;
            double offB = (random.nextDouble() - 0.5D) * 2.0D * amplitude * taper;
            Vec3 current = i == segments ? end : base.add(sideA.scale(offA)).add(sideB.scale(offB));
            line(level, previous, current, main, Math.max(3, (int) Math.ceil(previous.distanceTo(current) * 7.0D)), 0.02D, 0.0D, 1);
            line(level, previous, current, accent, Math.max(3, (int) Math.ceil(previous.distanceTo(current) * 5.0D)), 0.01D, 0.0D, 2);
            previous = current;
        }
    }

    private static void ring(ServerLevel level, Vec3 center, ParticleOptions particle, double radius, int count, double yOffset, double speed) {
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            double y = center.y + yOffset;
            level.sendParticles(particle, x, y, z, 1, 0.0D, 0.01D, 0.0D, speed);
        }
    }
}
