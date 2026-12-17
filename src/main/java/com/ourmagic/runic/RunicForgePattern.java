package com.ourmagic.runic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import com.ourmagic.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;

/** Initial symmetric 5x5 forge blueprint, centered on a dedicated forge core.
 * Validation is read-only and never loads missing chunks. */
public final class RunicForgePattern {
    private RunicForgePattern() {}

    public record Requirement(int x, int y, int z, Block block) {}
    public record Validation(boolean complete, List<BlockPos> missing, List<BlockPos> unloaded) {}

    public static List<Requirement> tierOne() {
        List<Requirement> cells = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                cells.add(new Requirement(x, -1, z, ModBlocks.RUNIC_FORGE_BRICKS.get()));
            }
        }
        cells.add(new Requirement(0, 0, 0, ModBlocks.RUNE_FORGE_CORE.get()));
        for (int x : new int[]{-2, 2}) {
            for (int z : new int[]{-2, 2}) {
                cells.add(new Requirement(x, 0, z, ModBlocks.RUNIC_FORGE_BRICKS.get()));
                cells.add(new Requirement(x, 1, z, ModBlocks.RUNIC_FORGE_BRICKS.get()));
                cells.add(new Requirement(x, 2, z, ModBlocks.RUNIC_STABILIZER.get()));
            }
        }
        cells.add(new Requirement(0, 0, -2, ModBlocks.ARCANE_CRUCIBLE.get()));
        cells.add(new Requirement(0, 0, 2, ModBlocks.RUNIC_ASSEMBLY_ALTAR.get()));
        cells.add(new Requirement(-2, 0, 0, ModBlocks.RUNIC_CASTING_BASIN.get()));
        cells.add(new Requirement(2, 0, 0, ModBlocks.RUNE_ENGRAVER.get()));
        return List.copyOf(cells);
    }

    public static Validation validate(Level level, BlockPos core) {
        List<BlockPos> missing = new ArrayList<>();
        List<BlockPos> unloaded = new ArrayList<>();
        for (Requirement cell : tierOne()) {
            BlockPos pos = core.offset(cell.x(), cell.y(), cell.z());
            if (!level.hasChunkAt(pos)) {
                unloaded.add(pos);
            } else if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).is(cell.block())) {
                missing.add(pos);
            }
        }
        return new Validation(missing.isEmpty() && unloaded.isEmpty(),
                List.copyOf(missing), List.copyOf(unloaded));
    }
}
