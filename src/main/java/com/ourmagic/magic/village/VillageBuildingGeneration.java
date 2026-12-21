package com.ourmagic.magic.village;

import com.ourmagic.command.OurMagicCommands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Experimental post-generation village extension. Never loads additional chunks
 * intentionally and only considers newly generated village start chunks.
 */
@Mod.EventBusSubscriber(modid = "ourmagic")
public final class VillageBuildingGeneration {
    private VillageBuildingGeneration() {}

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)) return;
        ChunkPos chunk = event.getChunk().getPos();
        // Defer block changes until the chunk load callback has completed.
        level.getServer().tell(new net.minecraft.server.TickTask(
                level.getServer().getTickCount(), () -> tryGenerate(level, chunk)));
    }

    private static void tryGenerate(ServerLevel level, ChunkPos chunk) {
        if (!level.hasChunk(chunk.x, chunk.z)) return;
        var loaded = level.getChunk(chunk.x, chunk.z);
        boolean villageStart = loaded.getAllStarts().entrySet().stream().anyMatch(entry ->
                entry.getValue().isValid() && level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                        .getResourceKey(entry.getKey())
                        .flatMap(key -> level.registryAccess()
                                .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolder(key))
                        .map(holder -> holder.is(StructureTags.VILLAGE)).orElse(false));
        if (!villageStart) return;
        if (VillageDevelopmentData.get(level).register(chunk))
            VillageResourceBootstrap.seed(level, chunk);
        VillageShrineGeneration.register(level, chunk);
        var random = net.minecraft.util.RandomSource.create(level.getSeed() ^ chunk.toLong());
        if (random.nextInt(4) != 0) return;
        String[] types = {"arcane_tower", "runic_smithy", "alchemist_cottage", "guardian_barracks"};
        String type = types[random.nextInt(types.length)];
        // Keep the entire prototype inside the loaded start chunk.
        for (int attempt = 0; attempt < 4; attempt++) {
            int x = chunk.getMinBlockX() + random.nextInt(6);
            int z = chunk.getMinBlockZ() + random.nextInt(10);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos origin = new BlockPos(x, y + 1, z);
            int width = type.equals("guardian_barracks") ? 11 : type.equals("runic_smithy") ? 9 : 7;
            boolean flat = true;
            for (int dx = 0; dx < width && flat; dx++) {
                for (int dz = 0; dz < 7; dz++) {
                    if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) != y
                            || !isVillageGround(level, new BlockPos(x + dx, y - 1, z + dz))) {
                        flat = false;
                        break;
                    }
                }
            }
            if (!flat) continue;
            if (OurMagicCommands.placeVillageBuilding(level.getServer().createCommandSourceStack()
                    .withLevel(level).withSuppressedOutput(), type, origin) > 0) return;
        }
    }
    public static boolean isVillageGround(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(net.minecraft.tags.BlockTags.DIRT)
                || state.is(net.minecraft.tags.BlockTags.SAND)
                || state.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK);
    }
}
