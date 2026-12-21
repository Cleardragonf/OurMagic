package com.ourmagic.magic.village;

import com.ourmagic.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.core.BlockPos;
import net.minecraftforge.event.entity.raid.RaidEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vanilla raid membership, not an independent invasion scheduler. */
@Mod.EventBusSubscriber(modid = "ourmagic")
public final class VillageRaidReinforcements {
    private VillageRaidReinforcements() {}
    @SubscribeEvent
    public static void wave(RaidEvent.RaidSpawnWaveEvent event) {
        ServerLevel level = event.getRaiders().isEmpty() ? null : (ServerLevel) event.getRaiders().iterator().next().level();
        if (level == null) return;
        var raid = event.getRaid();
        int wave = raid.getGroupsSpawned();
        if (event.getRaiders().isEmpty()) return;
        Raider anchor = event.getRaiders().iterator().next();
        BlockPos pos = anchor.blockPosition();
        if (!level.hasChunkAt(pos)) return;
        String marker = "OurMagicReinforcedWave" + wave;
        if (anchor.getPersistentData().getBoolean(marker)) return;
        anchor.getPersistentData().putBoolean(marker, true);
        for (var unit : VillageRaidPolicy.reinforcements(wave, level.getDifficulty().getId())) {
            Raider mob = switch (unit) {
                case THRALL -> ModEntities.CORRUPTED_THRALL.get().create(level);
                case RANGER -> ModEntities.CORRUPTED_RANGER.get().create(level);
                case ARCANIST -> ModEntities.CORRUPTED_ARCANIST.get().create(level);
                case GOLEM -> ModEntities.CORRUPTED_GOLEM.get().create(level);
            };
            if (mob == null) continue;
            raid.joinRaid(wave, mob, pos, false);
        }
    }
}
