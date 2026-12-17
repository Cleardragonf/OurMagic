package com.ourmagic.magic.utility;

import com.ourmagic.magic.spell.payloads.PayloadEffect;
import com.ourmagic.magic.spell.runtime.*;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import java.util.Set;

public final class UtilityPayload implements PayloadEffect {
    private final String operation;
    public UtilityPayload(String operation) { this.operation=operation; }
    public static boolean isUtility(String name) { return Set.of("copy","paste","pack","unpack").contains(name); }
    @Override public ParticleOptions particle(SpellBuildContext context) { return ParticleTypes.ENCHANT; }
    @Override public boolean apply(SpellContext context, SpellTarget target) {
        if (context.castIndex()!=0 || context.areaCast()) return false;
        return UtilityStructures.cast(context,operation);
    }
}
