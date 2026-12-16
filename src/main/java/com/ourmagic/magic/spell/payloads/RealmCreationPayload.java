package com.ourmagic.magic.spell.payloads;

import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.spell.runtime.SpellBuildContext;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Realm creation is handled by WorldRituals before ordinary payload execution. */
public final class RealmCreationPayload implements PayloadEffect {
    @Override public ParticleOptions particle(SpellBuildContext context){return ParticleTypes.REVERSE_PORTAL;}
    @Override public boolean apply(SpellContext context,SpellTarget target){return false;}
}
