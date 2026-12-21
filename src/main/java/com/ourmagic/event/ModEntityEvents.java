package com.ourmagic.event;

import com.ourmagic.OurMagic;
import com.ourmagic.entity.WarlockEntity;
import com.ourmagic.registry.ModEntities;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntityEvents {
    private ModEntityEvents() {
    }

    @SubscribeEvent
    public static void entityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.RUNIC_SENTINEL.get(), com.ourmagic.entity.RunicSentinelEntity.createAttributes().build());
        event.put(ModEntities.SPELLWARDEN.get(), com.ourmagic.entity.SpellwardenEntity.createAttributes().build());
        event.put(ModEntities.ARCANE_RANGER.get(), com.ourmagic.entity.ArcaneRangerEntity.createAttributes().build());
        event.put(ModEntities.RUNIC_GOLEM.get(), com.ourmagic.entity.RunicGolemEntity.createAttributes().build());
        event.put(ModEntities.CORRUPTED_THRALL.get(), com.ourmagic.entity.CorruptedThrallEntity.createAttributes().build());
        event.put(ModEntities.CORRUPTED_RANGER.get(), com.ourmagic.entity.CorruptedRangerEntity.createAttributes().build());
        event.put(ModEntities.CORRUPTED_ARCANIST.get(), com.ourmagic.entity.CorruptedArcanistEntity.createAttributes().build());
        event.put(ModEntities.CORRUPTED_GOLEM.get(), com.ourmagic.entity.CorruptedGolemEntity.createAttributes().build());

        event.put(ModEntities.WARLOCK.get(), WarlockEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(ModEntities.WARLOCK.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
    }
}
