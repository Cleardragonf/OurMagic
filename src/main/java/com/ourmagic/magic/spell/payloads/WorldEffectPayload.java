package com.ourmagic.magic.spell.payloads;

import com.ourmagic.magic.Spell;
import com.ourmagic.magic.spell.runtime.SpellBuildContext;
import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import com.ourmagic.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import java.util.Set;

/** Recipe component, executed once at the selected area origin rather than per victim. */
public final class WorldEffectPayload implements PayloadEffect {
    @Override public boolean apply(SpellContext context, SpellTarget target) { return false; }
    @Override public ParticleOptions particle(SpellBuildContext context) { return ModParticles.FROST_SHARD.get(); }
    @Override public Set<String> supportedUpgrades(SpellBuildContext context) {
        return Set.of(Spell.UPGRADE_DURATION, Spell.UPGRADE_RADIUS, Spell.UPGRADE_DAMAGE);
    }
}
