package com.ourmagic.magic.village;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** Dimension-local settlement identity and resource ledger. All mutations on the server thread. */
public final class VillageDevelopmentData extends SavedData {
    private static final String ID = "ourmagic_village_development";
    public enum Resource { WOOD, STONE, FOOD }
    public enum Work { BUILD, HARVEST_WOOD, MINE_STONE, REQUEST_SUPPLIES, IDLE }
    // Village-only construction cost; does not alter vanilla recipes.
    public static final int BED_WOOD_COST = 3;
    private static final int MAX_STOCK = 100000;
    private final Map<Long, Settlement> settlements = new LinkedHashMap<>();
    private static final class Settlement {
        final int[] stock = new int[Resource.values().length];
        int population;
        int beds;
        long observedAt = -1;
    }
    public static VillageDevelopmentData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageDevelopmentData::load, VillageDevelopmentData::new, ID);
    }
    public boolean register(ChunkPos start) {
        if (settlements.putIfAbsent(start.toLong(), new Settlement()) != null) return false;
        setDirty();
        return true;
    }
    public boolean contains(ChunkPos start) { return settlements.containsKey(start.toLong()); }
    public void observe(ChunkPos start, int population, int beds, long gameTime) {
        Settlement s = require(start);
        s.population = Math.max(0, population);
        s.beds = Math.max(0, beds);
        s.observedAt = gameTime;
        setDirty();
    }
    public List<Long> settlementKeys() { return List.copyOf(settlements.keySet()); }
    public int population(ChunkPos start) { return require(start).population; }
    public long observedAt(ChunkPos start) { return require(start).observedAt; }
    public int bedWoodDemand(ChunkPos start) {
        return Math.min(64, housingShortage(start)) * BED_WOOD_COST;
    }
    public int housingShortage(ChunkPos start) {
        Settlement s = require(start);
        return s.observedAt < 0 || s.population == 0 ? 0 : (int)Math.max(0L, (long)s.population - s.beds + 2);
    }
    public int stock(ChunkPos start, Resource resource) {
        return require(start).stock[resource.ordinal()];
    }
    /** Returns accepted quantity; callers must account for overflow. */
    public int deposit(ChunkPos start, Resource resource, int amount) {
        if (amount < 0) throw new IllegalArgumentException("negative deposit");
        Settlement s = require(start);
        int i = resource.ordinal();
        int accepted = Math.min(amount, MAX_STOCK - s.stock[i]);
        s.stock[i] += accepted;
        if (accepted > 0) setDirty();
        return accepted;
    }
    /** Atomic debit of the complete construction cost. */
    public boolean consume(ChunkPos start, int wood, int stone) {
        if (wood < 0 || stone < 0) throw new IllegalArgumentException("negative cost");
        Settlement s = require(start);
        int w = Resource.WOOD.ordinal(), r = Resource.STONE.ordinal();
        if (s.stock[w] < wood || s.stock[r] < stone) return false;
        s.stock[w] -= wood;
        s.stock[r] -= stone;
        if (wood > 0 || stone > 0) setDirty();
        return true;
    }
    /** Pure task selection; does not change profession or generate resources. */
    public Work chooseWork(ChunkPos start, boolean danger, boolean hasProject,
                           int woodNeeded, int stoneNeeded, boolean lumberjack, boolean miner) {
        if (danger) return Work.IDLE;
        boolean wood = stock(start, Resource.WOOD) < Math.max(0, woodNeeded);
        boolean stone = stock(start, Resource.STONE) < Math.max(0, stoneNeeded);
        if (wood && !lumberjack) return Work.HARVEST_WOOD;
        if (stone && !miner) return Work.MINE_STONE;
        if (wood || stone) return Work.REQUEST_SUPPLIES;
        return hasProject ? Work.BUILD : Work.IDLE;
    }
    private Settlement require(ChunkPos start) {
        Settlement s = settlements.get(start.toLong());
        if (s == null) throw new IllegalArgumentException("unknown settlement");
        return s;
    }
    private static VillageDevelopmentData load(CompoundTag tag) {
        VillageDevelopmentData data = new VillageDevelopmentData();
        for (Tag raw : tag.getList("Settlements", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Settlement s = new Settlement();
            for (Resource resource : Resource.values())
                s.stock[resource.ordinal()] = Math.max(0, Math.min(MAX_STOCK, entry.getInt(resource.name())));
            s.population = Math.max(0, entry.getInt("Population"));
            s.beds = Math.max(0, entry.getInt("Beds"));
            s.observedAt = entry.contains("ObservedAt") ? entry.getLong("ObservedAt") : -1;
            data.settlements.put(entry.getLong("Start"), s);
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        settlements.forEach((key, s) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Start", key);
            entry.putInt("Population", s.population);
            entry.putInt("Beds", s.beds);
            entry.putLong("ObservedAt", s.observedAt);
            for (Resource resource : Resource.values())
                entry.putInt(resource.name(), s.stock[resource.ordinal()]);
            list.add(entry);
        });
        tag.put("Settlements", list);
        return tag;
    }
}
