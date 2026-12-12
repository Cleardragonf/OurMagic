package com.ourmagic.magic.spell.runtime;

import com.ourmagic.magic.spell.shapes.SpellTarget;
import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

/** Bounded, server-authoritative local weather. Never changes dimension weather. */
public final class WorldSpellEffects {
    private WorldSpellEffects() {}

    public static boolean startFrost(SpellContext context, SpellTarget origin, double baseRadius) {
        if (!(context.level() instanceof ServerLevel level) || baseRadius <= 0) return false;
        UUID owner = context.player().getUUID();
        UUID anchor = origin.entity().map(Entity::getUUID).orElse(null);
        double radius = Math.max(2, Math.min(8, baseRadius * context.radiusMultiplier()));
        int duration = Math.max(40, Math.min(300, Math.round(120 * context.durationMultiplier())));
        if (WorldWards.isMagicSuppressedAt(level, BlockPos.containing(origin.position()))) return false;
        pulse(level, owner, anchor, origin.position(), radius, duration);
        return true;
    }

    private static void pulse(ServerLevel level, UUID owner, UUID anchor, Vec3 fixed, double radius, int remaining) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
        if (caster == null || caster.level() != level || !caster.isAlive()) return;
        Entity entity = anchor == null ? null : level.getEntity(anchor);
        if (anchor != null && (entity == null || !entity.isAlive())) return;
        Vec3 center = entity == null ? fixed : entity.position();
        if (!level.hasChunkAt(BlockPos.containing(center))) return;
        level.sendParticles(ModParticles.FROST_SHARD.get(), center.x, center.y + 2.6, center.z,
                24, radius * 0.55, 1.0, radius * 0.55, 0.035);
        level.sendParticles(ModParticles.WIND_WISP.get(), center.x, center.y + 0.8, center.z,
                10, radius * 0.45, 0.6, radius * 0.45, 0.025);
        if ((remaining / 5) % 2 == 0) {
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(radius, 3, radius),
                    v -> v.isAlive() && !MagicAllies.isAlly(caster, v))) {
                if (victim.position().distanceToSqr(center) <= radius * radius
                        && !WorldWards.isMagicSuppressedAt(level, victim.blockPosition())) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 1));
                }
            }
            for (int i = 0; i < 8; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2;
                double distance = Math.sqrt(level.random.nextDouble()) * radius;
                BlockPos pos = BlockPos.containing(center.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos at = pos.offset(0, dy, 0);
                    if (!level.hasChunkAt(at) || !level.mayInteract(caster, at)) continue;
                    BlockState state = level.getBlockState(at);
                    if (state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0
                            && level.getBlockState(at.above()).isAir()) {
                        if (!WorldWards.blocksWorldSpell(level, at, caster)) {
                            level.setBlockAndUpdate(at, Blocks.FROSTED_ICE.defaultBlockState());
                            level.scheduleTick(at, Blocks.FROSTED_ICE, 60 + level.random.nextInt(60));
                        }
                        break;
                    }
                    if (state.isAir() && level.getBlockState(at.below()).is(Blocks.WATER)) continue;
                    BlockState snow = Blocks.SNOW.defaultBlockState();
                    if (state.isAir() && snow.canSurvive(level, at) && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) {
                        if (!WorldWards.blocksWorldSpell(level, at, caster)) level.setBlockAndUpdate(at, snow);
                        break;
                    }
                }
            }
        }
        if (remaining > 5) DelayedSpellCasts.schedule(level, 5, () -> pulse(level, owner, anchor, fixed, radius, remaining - 5));
    }
}
