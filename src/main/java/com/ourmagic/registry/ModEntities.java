package com.ourmagic.registry;

import com.ourmagic.OurMagic;
import com.ourmagic.entity.WarlockEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, OurMagic.MOD_ID);

    public static final RegistryObject<EntityType<WarlockEntity>> WARLOCK = ENTITIES.register("warlock",
            () -> EntityType.Builder.of(WarlockEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build(OurMagic.MOD_ID + ":warlock"));

    public static final RegistryObject<EntityType<com.ourmagic.entity.RunicSentinelEntity>> RUNIC_SENTINEL = ENTITIES.register("runic_sentinel",
            () -> EntityType.Builder.of(com.ourmagic.entity.RunicSentinelEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build(OurMagic.MOD_ID + ":runic_sentinel"));

    public static final RegistryObject<EntityType<com.ourmagic.entity.SpellwardenEntity>> SPELLWARDEN = ENTITIES.register("spellwarden",
            () -> EntityType.Builder.of(com.ourmagic.entity.SpellwardenEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build(OurMagic.MOD_ID + ":spellwarden"));

    public static final RegistryObject<EntityType<com.ourmagic.entity.ArcaneRangerEntity>> ARCANE_RANGER = ENTITIES.register("arcane_ranger",
            () -> EntityType.Builder.of(com.ourmagic.entity.ArcaneRangerEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build(OurMagic.MOD_ID + ":arcane_ranger"));

    public static final RegistryObject<EntityType<com.ourmagic.entity.RunicGolemEntity>> RUNIC_GOLEM = ENTITIES.register("runic_golem",
            () -> EntityType.Builder.of(com.ourmagic.entity.RunicGolemEntity::new, MobCategory.CREATURE)
                    .sized(1.4F, 2.7F).clientTrackingRange(8).build(OurMagic.MOD_ID + ":runic_golem"));

    private ModEntities() {
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
