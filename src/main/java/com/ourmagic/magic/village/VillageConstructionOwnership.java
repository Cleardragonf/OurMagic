package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageConstructionOwnership extends SavedData {
    private static final String ID="ourmagic_construction_ownership";
    private final Map<Long,Long> owners=new HashMap<>();
    public static VillageConstructionOwnership get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageConstructionOwnership::load,VillageConstructionOwnership::new,ID);
    }
    public boolean owns(ChunkPos settlement,BlockPos pos) {
        return java.util.Objects.equals(owners.get(pos.asLong()),settlement.toLong());
    }
    public void record(ChunkPos settlement,BlockPos pos) {
        owners.put(pos.asLong(),settlement.toLong());setDirty();
    }
    public void revoke(BlockPos pos) {
        if(owners.remove(pos.asLong())!=null)setDirty();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if(event.getLevel() instanceof ServerLevel level)get(level).revoke(event.getPos());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if(event.getLevel() instanceof ServerLevel level) {
            var data=get(level);
            data.revoke(event.getPos());
            if(event instanceof BlockEvent.EntityMultiPlaceEvent multi)
                for(var snapshot:multi.getReplacedBlockSnapshots())data.revoke(snapshot.getPos());
        }
    }
    private static VillageConstructionOwnership load(CompoundTag tag) {
        var data=new VillageConstructionOwnership();
        for(Tag raw:tag.getList("Blocks",Tag.TAG_COMPOUND)) {
            CompoundTag entry=(CompoundTag)raw;
            data.owners.put(entry.getLong("Pos"),entry.getLong("Settlement"));
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list=new ListTag();
        owners.forEach((pos,settlement)->{
            CompoundTag entry=new CompoundTag();
            entry.putLong("Pos",pos);entry.putLong("Settlement",settlement);list.add(entry);
        });
        tag.put("Blocks",list);return tag;
    }
}
