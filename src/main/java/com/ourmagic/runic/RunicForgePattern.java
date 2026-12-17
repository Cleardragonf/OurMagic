package com.ourmagic.runic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.List;

/** Initial symmetric 5x5 forge blueprint, centered on a lodestone.
 * Validation is read-only and never loads missing chunks. */
public final class RunicForgePattern {
    private RunicForgePattern() {}

    public record Requirement(int x, int y, int z, Block block) {}
    public record Validation(boolean complete, List<BlockPos> missing, List<BlockPos> unloaded) {}

    public static List<Requirement> tierOne() {
        List<Requirement> cells = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                cells.add(new Requirement(x, -1, z, Blocks.POLISHED_DEEPSLATE));
            }
        }
        cells.add(new Requirement(0, 0, 0, Blocks.LODESTONE));
        for (int x : new int[]{-2, 2}) {
            for (int z : new int[]{-2, 2}) {
                cells.add(new Requirement(x, 0, z, Blocks.DEEPSLATE_BRICKS));
                cells.add(new Requirement(x, 1, z, Blocks.DEEPSLATE_BRICKS));
                cells.add(new Requirement(x, 2, z, Blocks.AMETHYST_BLOCK));
            }
        }
        cells.add(new Requirement(0, 0, -2, Blocks.CAULDRON));
        cells.add(new Requirement(0, 0, 2, Blocks.ANVIL));
        cells.add(new Requirement(-2, 0, 0, Blocks.SMITHING_TABLE));
        cells.add(new Requirement(2, 0, 0, Blocks.ENCHANTING_TABLE));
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
