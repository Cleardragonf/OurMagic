package com.ourmagic.magic.spell.payloads;

import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.spell.runtime.SpellVfx;
import com.ourmagic.magic.spell.runtime.SpellBuildContext;
import com.ourmagic.magic.spell.shapes.SpellTarget;

import com.ourmagic.magic.Spell;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class FreezePayload implements PayloadEffect {
    @Override
    public ParticleOptions particle(SpellBuildContext context) {
        return ParticleTypes.SNOWFLAKE;
    }

    @Override
    public Set<String> supportedUpgrades(SpellBuildContext context) {
        return Set.of(Spell.UPGRADE_DURATION);
    }

    @Override
    public boolean apply(SpellContext context, SpellTarget target) {
        boolean applied = false;
        if (target.entity().isPresent() && target.entity().get() instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.round(100 * context.data().activeUtilityMultiplier() * context.durationMultiplier()), 2));
            applied = true;
        }
        if (target.block().isPresent() && context.level().getBlockState(target.block().get()).is(Blocks.WATER)) {
            var pos=target.block().get();
            if(context.data().template().equals("runic_equipment")){
                if(!com.ourmagic.runic.RunicEnvironmentalTargets.canFreeze(context.player(),target,context.wand()))return false;
                var snapshot=net.minecraftforge.common.util.BlockSnapshot.create(context.level().dimension(),context.level(),pos);
                if(!context.level().setBlock(pos,Blocks.FROSTED_ICE.defaultBlockState(),3))return false;
                if(net.minecraftforge.event.ForgeEventFactory.onBlockPlace(context.player(),snapshot,net.minecraft.core.Direction.UP)){
                    snapshot.restore(true,false);return false;
                }
                context.level().scheduleTick(pos,Blocks.FROSTED_ICE,60+context.player().getRandom().nextInt(60));
            }else context.level().setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
            applied = true;
        }

        if (target.entity().isEmpty() && target.block().isEmpty()) {
            applied = true;
        }

        if (applied) {
            Vec3 start = context.player().getEyePosition().add(context.player().getLookAngle().scale(0.55D));
            SpellVfx.frostBurst(context, target.position().add(0.0D, 0.1D, 0.0D), 0.82D);
            context.beam(target.position(), ParticleTypes.SNOWFLAKE);
            context.burst(start.add(target.position()).scale(0.5D), ParticleTypes.SNOWFLAKE, 8, 0.25D, 0.01D);
            context.burst(target.position(), ParticleTypes.SNOWFLAKE, 26, 0.55D, 0.03D);
        }
        return applied;
    }
}
