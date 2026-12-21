package com.ourmagic.magic.village;

import com.ourmagic.command.OurMagicCommands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.LinkedHashSet;
import java.util.Set;

/** Persistent, bounded post-generation placement; never requests missing chunks. */
@Mod.EventBusSubscriber(modid = "ourmagic")
public final class VillageShrineGeneration extends SavedData {
    private static final String ID = "ourmagic_village_shrine_generation";
    private final Set<Long> pending = new LinkedHashSet<>();
    private final Set<Long> completed = new LinkedHashSet<>();

    private static VillageShrineGeneration get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageShrineGeneration::load,
                VillageShrineGeneration::new, ID);
    }

    private static VillageShrineGeneration load(CompoundTag tag) {
        VillageShrineGeneration data = new VillageShrineGeneration();
        for (long pos : tag.getLongArray("Pending")) data.pending.add(pos);
        for (long pos : tag.getLongArray("Completed")) data.completed.add(pos);
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Pending", pending.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("Completed", completed.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    public static void register(ServerLevel level, ChunkPos start) {
        VillageShrineGeneration data = get(level);
        long key = start.toLong();
        if (!data.completed.contains(key) && data.pending.add(key)) data.setDirty();
    }

    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.getGameTime() % 100 != 0) return;
        VillageShrineGeneration data = get(level);
        int checked = 0;
        // Rotate unloaded candidates so they cannot starve later villages.
        var iterator = data.pending.iterator();
        var deferred = new java.util.ArrayList<Long>();
        while (iterator.hasNext() && checked++ < 8) {
            long key = iterator.next();
            iterator.remove();
            ChunkPos start = new ChunkPos(key);
            if (!ready(level, start)) {
                deferred.add(key);
                continue;
            }
            // One bounded attempt per village start, including unsuitable terrain.
            tryPlace(level, start);
            data.completed.add(key);
            data.setDirty();
        }
        data.pending.addAll(deferred);
    }

    private static boolean ready(ServerLevel level, ChunkPos start) {
        // Candidate centers are at most 16 blocks from the start center;
        // perimeter stones extend another 12 blocks.
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                if (!level.hasChunk(start.x + dx, start.z + dz)) return false;
        return true;
    }

    private static void tryPlace(ServerLevel level, ChunkPos start) {
        int cx = start.getMinBlockX() + 8, cz = start.getMinBlockZ() + 8;
        int[] offsets = {0, -8, 8, -16, 16};
        for (int dx : offsets) for (int dz : offsets) {
            int x = cx + dx, z = cz + dz;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos origin = new BlockPos(x, y, z);
            if (!safeSite(level, origin)) continue;
            // Stop even if ward registration fails: the command may have placed blocks.
            OurMagicCommands.placeVillageShrine(level.getServer().createCommandSourceStack()
                    .withLevel(level).withSuppressedOutput(), origin, true);
            return;
        }
    }

    private static boolean safeSite(ServerLevel level, BlockPos origin) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++)
            if (!clearColumn(level, origin.offset(x, 0, z), 3)) return false;
        for (int x : new int[]{-12, 12}) for (int z : new int[]{-12, 12})
            if (!clearColumn(level, origin.offset(x, 0, z), 1)) return false;
        return true;
    }

    private static boolean clearColumn(ServerLevel level, BlockPos pos, int height) {
        if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos.below())
                || level.isOutsideBuildHeight(pos.above(height - 1))
                || !level.getWorldBorder().isWithinBounds(pos)
                || !VillageBuildingGeneration.isVillageGround(level, pos.below())) return false;
        for (int y = 0; y < height; y++)
            if (!level.getBlockState(pos.above(y)).isAir()) return false;
        return true;
    }
}
