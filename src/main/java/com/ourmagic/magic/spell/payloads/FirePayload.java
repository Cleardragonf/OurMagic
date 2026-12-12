package com.ourmagic.magic.spell.payloads;

import com.ourmagic.magic.Spell;
import com.ourmagic.magic.spell.runtime.MagicDamageSources;
import com.ourmagic.magic.spell.runtime.SpellBuildContext;
import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.spell.runtime.SpellVfx;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class FirePayload implements PayloadEffect {
    @Override
    public ParticleOptions particle(SpellBuildContext context) {
        return ParticleTypes.FLAME;
    }

    @Override
    public Set<String> supportedUpgrades(SpellBuildContext context) {
        return Set.of(Spell.UPGRADE_DAMAGE, Spell.UPGRADE_DURATION, Spell.UPGRADE_MULTISTRIKE, Spell.UPGRADE_CHAINING);
    }

    @Override
    public boolean apply(SpellContext context, SpellTarget target) {
        if (target.entity().isEmpty() || !(target.entity().get() instanceof LivingEntity living)) {
            return false;
        }

        int burnSeconds = Math.max(2, Math.round(4.0F * context.durationMultiplier() * context.utilityPower()));
        living.setSecondsOnFire(burnSeconds);
        living.hurt(MagicDamageSources.playerMagic(context.level(), context.player()), 2.0F * context.damagePower());

        Vec3 start = context.player().getEyePosition().add(context.player().getLookAngle().scale(0.65D));
        Vec3 impact = living.position().add(0.0D, living.getBbHeight() * 0.55D, 0.0D);
        SpellVfx.fireBeam(context, start, impact);
        SpellVfx.fireImpact(context, impact, 1.0D);
        return true;
    }
}
