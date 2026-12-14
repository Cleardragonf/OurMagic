package com.ourmagic.magic.spell.runtime;

import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Local weather, bounded work and one active field per caster per dimension. */
public final class WorldSpellEffects {
    private WorldSpellEffects() {}
    private record Key(ServerLevel level, UUID owner) {}
    private record Storm(UUID anchor, Vec3 fixed, double radius, int duration, WeatherRecipe.Type type, boolean gust, float damage) {}
    private static final Map<Key, Storm> ACTIVE = new HashMap<>();

    public static boolean startFrost(SpellContext context, SpellTarget origin, double baseRadius) {
        if (!(context.level() instanceof ServerLevel level) || baseRadius <= 0) return false;
        var parts = SpellRegistry.payloadParts(context.spell().key());
        var params = SpellRegistry.worldEffect(context.spell().key());
        if (params == null || WorldWards.isMagicSuppressedAt(level, BlockPos.containing(origin.position()))) return false;
        Key key = new Key(level, context.player().getUUID());
        Storm storm = new Storm(origin.entity().map(Entity::getUUID).orElse(null), origin.position(),
                Math.max(2, Math.min(32, params.radius() * baseRadius / 4 * context.radiusMultiplier())),
                Math.max(20, Math.min(1200, Math.round(params.duration() * 20 * context.durationMultiplier()))),
                WeatherRecipe.type(parts), parts.contains("push"), Math.max(0.5F, Math.min(8F, context.damagePower())));
        ACTIVE.put(key, storm);
        pulse(key, storm, 0);
        return true;
    }

    private static void pulse(Key key, Storm storm, int elapsed) {
        if (ACTIVE.get(key) != storm) return;
        ServerLevel level = key.level();
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(key.owner());
        Entity entity = storm.anchor() == null ? null : level.getEntity(storm.anchor());
        if (caster == null || caster.level() != level || !caster.isAlive()
                || storm.anchor() != null && (entity == null || !entity.isAlive()) || elapsed >= storm.duration()) {
            ACTIVE.remove(key, storm);
            return;
        }
        Vec3 center = entity == null ? storm.fixed() : entity.position();
        if (!level.hasChunkAt(BlockPos.containing(center))) { ACTIVE.remove(key, storm); return; }
        double radius = storm.radius();
        double intensity = Math.min(1, 0.3 + elapsed / (storm.duration() * 0.6));
        int particles = (int)(20 + 35 * intensity);
        level.sendParticles(storm.type().particle(), center.x, center.y + 2.2, center.z,
                particles, radius * 0.55, 1.3, radius * 0.55, 0.04 + intensity * 0.06);
        if (storm.gust() || storm.type() == WeatherRecipe.Type.WIND) {
            level.sendParticles(ModParticles.WIND_WISP.get(), center.x, center.y + 1.1, center.z,
                    22, radius * 0.55, 0.8, radius * 0.55, 0.1);
        }
        if (storm.type() == WeatherRecipe.Type.WATER || storm.type() == WeatherRecipe.Type.LIGHTNING)
            level.sendParticles(ParticleTypes.FALLING_WATER, center.x, center.y + 3, center.z, 30, radius * 0.6, 1, radius * 0.6, 0.01);
        if (storm.type() == WeatherRecipe.Type.SAND)
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), center.x, center.y + 1, center.z, 20, radius * 0.6, 0.8, radius * 0.6, 0.07);
        if (elapsed % 10 == 0) {
            if (WorldWards.isMagicSuppressedAt(level, BlockPos.containing(center))) { ACTIVE.remove(key, storm); return; }
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 4, radius),
                    v -> v.isAlive() && !MagicAllies.isAlly(caster, v))) {
                if (victim.position().distanceToSqr(center) > radius * radius || !level.canSeeSky(victim.blockPosition().above())
                        || WorldWards.isMagicSuppressedAt(level, victim.blockPosition())) continue;
                affect(level, caster, victim, center, storm, elapsed, intensity);
            }
            int samples = (int)(8 + 24 * intensity);
            for (int i = 0; i < samples; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2;
                double distance = Math.sqrt(level.random.nextDouble()) * radius;
                BlockPos pos = BlockPos.containing(center.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
                terrain(level, caster, pos, storm, intensity);
            }
        }
        DelayedSpellCasts.schedule(level, 5, () -> pulse(key, storm, elapsed + 5));
    }

    private static void affect(ServerLevel level, ServerPlayer caster, LivingEntity v, Vec3 center, Storm storm, int elapsed, double intensity) {
        float damage = storm.damage() * (float)intensity;
        boolean hit = elapsed > 0 && elapsed % 20 == 0;
        switch (storm.type()) {
            case FROST -> {
                v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, storm.gust() ? 2 : 1));
                if (v.canFreeze()) {
                    v.setTicksFrozen(Math.min(v.getTicksRequiredToFreeze() + 20, v.getTicksFrozen() + (storm.gust() ? 45 : 25)));
                    if (hit && v.isFullyFrozen()) v.hurt(level.damageSources().freeze(), damage);
                }
            }
            case FIRE -> { v.setSecondsOnFire(2); if (hit) v.hurt(level.damageSources().onFire(), damage); }
            case LIGHTNING -> {
                if (hit) {
                    level.sendParticles(ModParticles.STORM_ARC.get(), v.getX(), v.getY() + 1, v.getZ(), 16, .35, 1, .35, .05);
                    v.hurt(level.damageSources().lightningBolt(), damage * 1.5F);
                }
            }
            case SAND -> { v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0)); if (hit) v.hurt(level.damageSources().magic(), damage); }
            case WATER -> { v.clearFire(); v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 0)); }
            case GRAVITY -> {
                Vec3 pull = center.subtract(v.position()).normalize().scale(.35 * intensity);
                v.push(pull.x, .04, pull.z); v.hurtMarked = true;
                if (hit) v.hurt(level.damageSources().magic(), damage);
            }
            case WIND -> { }
        }
        if (storm.gust() || storm.type() == WeatherRecipe.Type.WIND) {
            Vec3 delta = v.position().subtract(center);
            Vec3 direction = new Vec3(delta.x, 0, delta.z).normalize();
            if (direction.lengthSqr() < .01) direction = caster.getLookAngle().multiply(1, 0, 1).normalize();
            v.push(direction.x * .55 * intensity, .10 * intensity, direction.z * .55 * intensity);
            v.hurtMarked = true;
            if (hit && storm.type() != WeatherRecipe.Type.FROST) v.hurt(level.damageSources().magic(), damage * .5F);
            else if (hit && storm.type() == WeatherRecipe.Type.FROST && !v.isFullyFrozen()) v.hurt(level.damageSources().magic(), damage * .5F);
        }
    }

    private static void terrain(ServerLevel level, ServerPlayer caster, BlockPos pos, Storm storm, double intensity) {
        if (storm.type() != WeatherRecipe.Type.FROST && storm.type() != WeatherRecipe.Type.FIRE && storm.type() != WeatherRecipe.Type.SAND) return;
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos at = pos.offset(0, dy, 0);
            if (!level.hasChunkAt(at) || !level.mayInteract(caster, at) || !level.canSeeSky(at.above())) continue;
            BlockState state = level.getBlockState(at);
            if (storm.type() == WeatherRecipe.Type.FIRE) {
                if (state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.FROSTED_ICE) || state.is(Blocks.ICE)) {
                    if (!WorldWards.blocksWorldSpell(level, at, caster))
                        level.setBlockAndUpdate(at, state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
                    return;
                }
                continue;
            }
            if (storm.type() == WeatherRecipe.Type.SAND) {
                // At most one loose sand block per sampled column; no burial of occupied cells.
                if (state.isAir() && !level.getBlockState(at.below()).is(Blocks.SAND)
                        && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)
                        && intensity > .65 && level.random.nextInt(4) == 0
                        && level.getEntities(null, new AABB(at)).isEmpty()) {
                    if (!WorldWards.blocksWorldSpell(level, at, caster)) level.setBlockAndUpdate(at, Blocks.SAND.defaultBlockState());
                    return;
                }
                continue;
            }
            if (state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0 && level.getBlockState(at.above()).isAir()) {
                if (!WorldWards.blocksWorldSpell(level, at, caster)) {
                    level.setBlockAndUpdate(at, Blocks.FROSTED_ICE.defaultBlockState());
                    level.scheduleTick(at, Blocks.FROSTED_ICE, 60 + level.random.nextInt(60));
                }
                return;
            }
            if (state.is(Blocks.SNOW)) {
                if (!WorldWards.blocksWorldSpell(level, at, caster)) {
                    int layers = state.getValue(SnowLayerBlock.LAYERS);
                    if (layers < 8) {
                        BlockState next = state.setValue(SnowLayerBlock.LAYERS, Math.min(8, layers + (storm.gust() ? 2 : 1)));
                        if (level.getEntities(null, new AABB(at)).isEmpty()) level.setBlockAndUpdate(at, next);
                    } else if (storm.gust() && intensity > .75) level.setBlockAndUpdate(at, Blocks.POWDER_SNOW.defaultBlockState());
                }
                return;
            }
            if (state.isAir() && level.getBlockState(at.below()).is(Blocks.WATER)) continue;
            BlockState snow = Blocks.SNOW.defaultBlockState();
            if (state.isAir() && snow.canSurvive(level, at) && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) {
                if (!WorldWards.blocksWorldSpell(level, at, caster)) level.setBlockAndUpdate(at, snow);
                return;
            }
        }
    }
}
