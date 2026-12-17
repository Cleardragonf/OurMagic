package com.ourmagic.magic.utility;

import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.UUID;

/** The chest item carries a reference, never the actual contents. One ID can be redeemed only once. */
public final class PackedStructures extends SavedData {
    private final CompoundTag records = new CompoundTag();
    public static PackedStructures get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(PackedStructures::load, PackedStructures::new, "ourmagic_packed_structures");
    }
    public static PackedStructures load(CompoundTag tag) {
        PackedStructures data = new PackedStructures();
        data.records.merge(tag.getCompound("Records"));
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) { tag.put("Records", records.copy()); return tag; }
    public UUID add(CompoundTag structure) {
        UUID id = UUID.randomUUID();
        records.put(id.toString(), structure.copy()); setDirty(); return id;
    }
    public CompoundTag find(UUID id) { return id != null && records.contains(id.toString(), Tag.TAG_COMPOUND) ? records.getCompound(id.toString()).copy() : null; }
    public void remove(UUID id) { records.remove(id.toString()); setDirty(); }
}
