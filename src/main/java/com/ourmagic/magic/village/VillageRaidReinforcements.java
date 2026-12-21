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
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var raid = event.getRaid();
        int wave = raid.getGroupsSpawned();
        if (event.getRaiders().isEmpty()) return;
        Raider anchor = event.getRaiders().iterator().next();
        BlockPos pos = anchor.blockPosition();
        if (!level.hasChunkAt(pos)) return;
        for (var unit : VillageRaidPolicy.reinforcements(wave, level.getDifficulty().getId())) {
            // Only native Raider subclasses can safely join the vanilla boss bar.
            if (unit != VillageRaidPolicy.Unit.ARCANIST) continue;
            var mob = ModEntities.CORRUPTED_ARCANIST.get().create(level);
            if (mob == null) continue;
            raid.joinRaid(wave, mob, pos, false);
        }
    }
}
