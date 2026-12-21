package com.ourmagic.cooking;

import com.ourmagic.block.entity.PantryStorageEntity;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** Bounded loaded-chunk discovery and optimistic, server-thread ingredient claims. */
public final class ChefPantryService {
    private ChefPantryService() {}
    public record Source(BlockPos pos, int slot, ItemStack snapshot) {}
    public record Selection(ChefRecipePlanner.Plan recipe, List<Source> sources) {}

    public static List<Source> discover(ServerLevel level, BlockPos kitchen) {
        List<Source> sources = new ArrayList<>();
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(kitchen.offset(-8,-3,-8), kitchen.offset(8,3,8))) {
            if (!level.hasChunkAt(p)) continue;
            if (level.getBlockEntity(p) instanceof PantryStorageEntity) positions.add(p.immutable());
        }
        positions.sort(Comparator.comparingDouble((BlockPos p) -> p.distSqr(kitchen)).thenComparingLong(BlockPos::asLong));
        for (BlockPos p : positions) {
            if (!(level.getBlockEntity(p) instanceof PantryStorageEntity pantry)) continue;
            for (int i=0;i<pantry.slots();i++) {
                ItemStack stack=pantry.slot(i);
                if (!stack.isEmpty()) sources.add(new Source(p,i,stack.copy()));
            }
        }
        return List.copyOf(sources);
    }

    public static List<Selection> plan(ServerLevel level, BlockPos kitchen) {
        List<Source> sources=discover(level,kitchen);
        List<ItemStack> stacks=sources.stream().map(s -> s.snapshot().copy()).toList();
        return ChefRecipePlanner.available(level,stacks).stream().map(p -> new Selection(p,sources)).toList();
    }

    /** Must be called on the server thread. Revalidates every source before any extraction.
     *  Caller owns the returned items and must persist or return them.
     *  No long-lived locks: stale plans fail rather than consume another chef's supplies.
     */
    public static Optional<List<ItemStack>> claim(ServerLevel level, Selection selection) {
        if (!level.getServer().isSameThread()) return Optional.empty();
        List<ChefRecipePlanner.Allocation> allocations=selection.recipe().ingredients();
        Set<String> unique=new HashSet<>();
        for (var allocation:allocations) {
            if (allocation.sourceSlot()<0 || allocation.sourceSlot()>=selection.sources().size() || allocation.count()<=0) return Optional.empty();
            Source source=selection.sources().get(allocation.sourceSlot());
            if (!unique.add(source.pos().asLong()+":"+source.slot()) || !level.hasChunkAt(source.pos())) return Optional.empty();
            if (!(level.getBlockEntity(source.pos()) instanceof PantryStorageEntity pantry) || source.slot()<0 || source.slot()>=pantry.slots()) return Optional.empty();
            ItemStack current=pantry.slot(source.slot());
            if (!ItemStack.isSameItemSameTags(current,source.snapshot()) || current.getCount()<allocation.count()) return Optional.empty();
        }
        List<ItemStack> taken=new ArrayList<>();
        for (var allocation:allocations) {
            Source source=selection.sources().get(allocation.sourceSlot());
            PantryStorageEntity pantry=(PantryStorageEntity)level.getBlockEntity(source.pos());
            taken.add(pantry.extractExact(source.slot(),source.snapshot(),allocation.count()));
        }
        return Optional.of(List.copyOf(taken));
    }
}
