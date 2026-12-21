package com.ourmagic.magic.village;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.particles.ParticleTypes;
import com.ourmagic.magic.ward.WorldWards;

/** Dimension-local pressure, advanced only by a loaded settlement census. */
public final class VillageCorruptionData extends SavedData {
    private final Map<Long,Integer> pressure = new HashMap<>();
    private final Map<Long,Long> observed = new HashMap<>();
    public static VillageCorruptionData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageCorruptionData::load,
            VillageCorruptionData::new, "ourmagic_village_corruption");
    }
    public int pressure(ChunkPos start) { return pressure.getOrDefault(start.toLong(),0); }
    public static void observe(ServerLevel level, ChunkPos start, BlockPos center, int population, int threats) {
        var data = get(level);
        long key = start.toLong(), now = level.getGameTime();
        if (now - data.observed.getOrDefault(key, -200L) < 200) return;
        int before = data.pressure(start);
        boolean warded = before > 0 && purify(level, start, center);
        int after = VillageCorruptionPolicy.advance(before, population, threats, warded);
        data.pressure.put(key, after);
        data.observed.put(key, now);
        data.setDirty();
        int stage = VillageCorruptionPolicy.stage(after);
        if (stage > VillageCorruptionPolicy.stage(before)) {
            for (var player : level.players()) {
                if (player.distanceToSqr(center.getX()+0.5, center.getY()+0.5, center.getZ()+0.5) <= 4096)
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "Village corruption: " + (stage == 3 ? "Critical" : stage == 2 ? "Severe" : "Emerging")), false);
            }
        }
        if (stage > 0)
            level.sendParticles(ParticleTypes.PORTAL, center.getX()+0.5, center.getY()+1,
                center.getZ()+0.5, 4*VillageCorruptionPolicy.stage(after), 1.5, 0.5, 1.5, 0.1);
    }
    /** Try the center and registered building entrances; debit at most one ward per census. */
    private static boolean purify(ServerLevel level, ChunkPos start, BlockPos center) {
        if (WorldWards.supplyVillageGuardian(level, center, center, 10)) return true;
        var development = VillageDevelopmentData.get(level);
        var buildings = new java.util.LinkedHashMap<>(development.completedBuildings(start));
        buildings.putAll(development.residences(start));
        for (long p : development.cottages(start))
            buildings.putIfAbsent(p, VillageDevelopmentData.ProjectType.COTTAGE);
        int checked = 0;
        for (var entry : buildings.entrySet()) {
            if (++checked > 32) break;
            BlockPos p = BlockPos.of(entry.getKey()).offset(
                VillageConstructionTemplates.width(entry.getValue()) / 2, 1, -1);
            if (level.hasChunkAt(p) && WorldWards.supplyVillageGuardian(level,p,p,10)) return true;
        }
        return false;
    }
    public boolean raidEligible(ChunkPos start) {
        return VillageCorruptionPolicy.stage(pressure(start)) == 3;
    }
    private static VillageCorruptionData load(CompoundTag tag) {
        var data = new VillageCorruptionData();
        for (Tag raw : tag.getList("Settlements", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) raw;
            long key = entry.getLong("Start");
            data.pressure.put(key, Math.max(0, Math.min(VillageCorruptionPolicy.MAX, entry.getInt("Pressure"))));
            data.observed.put(key, entry.getLong("Observed"));
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        var list = new ListTag();
        pressure.forEach((key,value) -> {
            var entry = new CompoundTag();
            entry.putLong("Start", key);
            entry.putInt("Pressure", value);
            entry.putLong("Observed", observed.getOrDefault(key,0L));
            list.add(entry);
        });
        tag.put("Settlements",list);
        return tag;
    }
}
