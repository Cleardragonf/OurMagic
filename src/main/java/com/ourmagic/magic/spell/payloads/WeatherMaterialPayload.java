package com.ourmagic.magic.spell.payloads;
import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.spell.runtime.SpellBuildContext;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import com.ourmagic.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
/** Materials only usable in World Effect recipes. */
public final class WeatherMaterialPayload implements PayloadEffect {
    private final boolean water;
    private WeatherMaterialPayload(boolean water) { this.water = water; }
    public static WeatherMaterialPayload water() { return new WeatherMaterialPayload(true); }
    public static WeatherMaterialPayload sand() { return new WeatherMaterialPayload(false); }
    @Override public boolean apply(SpellContext context, SpellTarget target) { return false; }
    @Override public ParticleOptions particle(SpellBuildContext context) {
        return water ? ModParticles.WATER_GLINT.get() : ModParticles.EARTH_MOTE.get();
    }
}
