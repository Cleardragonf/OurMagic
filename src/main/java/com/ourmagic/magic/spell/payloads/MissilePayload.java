package com.ourmagic.magic.spell.payloads;

import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.spell.runtime.SpellVfx;
import com.ourmagic.magic.spell.runtime.DelayedSpellCasts;
import com.ourmagic.magic.spell.runtime.SpellBuildContext;
import com.ourmagic.magic.spell.shapes.SpellTarget;

import com.ourmagic.magic.Spell;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import com.ourmagic.magic.spell.runtime.MagicDamageSources;

import java.util.Optional;
import java.util.Set;

public class MissilePayload implements PayloadEffect {
    public static final DustParticleOptions PURPLE_PARTICLE = SpellVfx.ARCANE_PRIMARY;
    private static final int MAX_FLIGHT_TICKS = 32;
    private static final double SPEED = 0.72D;
    private static final double HIT_RADIUS = 0.75D;

    @Override
    public ParticleOptions particle(SpellBuildContext context) {
        return PURPLE_PARTICLE;
    }

    @Override
    public Set<String> supportedUpgrades(SpellBuildContext context) {
        return Set.of(Spell.UPGRADE_DAMAGE, Spell.UPGRADE_MULTISTRIKE);
    }

    @Override
    public boolean apply(SpellContext context, SpellTarget target) {
        if (!(context.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        Vec3 targetPos = overheadTarget(context, target);
        Vec3 start = context.areaCast()
                ? context.areaOrigin().orElse(context.player().getEyePosition()).add(0.0D, 0.35D, 0.0D)
                : context.selfShape()
                ? targetPos.add(0.0D, 7.5D, 0.0D)
                : context.player().getEyePosition().add(context.player().getLookAngle().scale(0.65D));
        Vec3 fallbackEnd = context.areaCast() ? target.position() : targetPos;
        if (fallbackEnd.distanceToSqr(start) < 0.001D) {
            fallbackEnd = start.add(context.player().getLookAngle().scale(18.0D));
        }

        Optional<LivingEntity> targetEntity = target.entity()
                .filter(entity -> entity instanceof LivingEntity)
                .map(entity -> (LivingEntity) entity)
                .filter(entity -> entity != context.player());
        fly(serverLevel, context, start, fallbackEnd, targetEntity, 0);

        if (context.castIndex() == 0) {
            SpellVfx.arcaneCharge(context, start);
        }
        return true;
    }

    private static Vec3 overheadTarget(SpellContext context, SpellTarget target) {
        return target.entity().filter(entity -> entity == context.player()).isPresent()
                ? context.player().getEyePosition().add(context.player().getLookAngle().scale(8.0D))
                : target.position();
    }

    private static void fly(ServerLevel level, SpellContext context, Vec3 position, Vec3 fallbackEnd, Optional<LivingEntity> targetEntity, int ticks) {
        Vec3 destination = targetEntity
                .filter(Entity::isAlive)
                .map(entity -> entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D))
                .orElse(fallbackEnd);
        Vec3 delta = destination.subtract(position);
        double distance = delta.length();

        SpellVfx.arcaneMissileTrail(level, position, delta);

        if (distance <= HIT_RADIUS || ticks >= MAX_FLIGHT_TICKS) {
            targetEntity.filter(Entity::isAlive).ifPresent(entity -> {
                entity.hurt(MagicDamageSources.playerMagic(level, context.player()), (float) (6.0D * context.damagePower()));
                SpellVfx.arcaneImpact(context, entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D), 1.0D);
            });
            if (targetEntity.isEmpty()) {
                SpellVfx.arcaneImpact(context, destination, 0.8D);
            }
            return;
        }

        Vec3 direction = delta.normalize();
        Vec3 next = position.add(direction.scale(Math.min(SPEED * context.data().power(), distance)));
        DelayedSpellCasts.schedule(level, 1, () -> fly(level, context, next, fallbackEnd, targetEntity, ticks + 1));
    }

}
