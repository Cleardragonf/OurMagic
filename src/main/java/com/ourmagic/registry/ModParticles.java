package com.ourmagic.registry;

import com.ourmagic.OurMagic;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, OurMagic.MOD_ID);

    public static final RegistryObject<SimpleParticleType> ARCANE_SPARK = PARTICLES.register("arcane_spark", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> RUNE_GLYPH = PARTICLES.register("rune_glyph", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> FIRE_EMBER = PARTICLES.register("fire_ember", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> WATER_GLINT = PARTICLES.register("water_glint", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> WIND_WISP = PARTICLES.register("wind_wisp", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> EARTH_MOTE = PARTICLES.register("earth_mote", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> STORM_ARC = PARTICLES.register("storm_arc", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> LIFE_BLOOM = PARTICLES.register("life_bloom", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> HOLY_MOTE = PARTICLES.register("holy_mote", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> DARK_WISP = PARTICLES.register("dark_wisp", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> FROST_SHARD = PARTICLES.register("frost_shard", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> BLOOD_DROP = PARTICLES.register("blood_drop", () -> new SimpleParticleType(true));

    private ModParticles() {
    }

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }
}
