package com.ourmagic.storage;

import com.ourmagic.OurMagic;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent same-dimension Quantum Storage Core networks.
 *
 * Each network is a set of physically separate cores. Any member core can be
 * opened as a terminal into the storage bays discovered around every other
 * member core, regardless of distance within the dimension.
 */
public final class QuantumStorageLinks extends SavedData {
    private static final String DATA_NAME = OurMagic.MOD_ID + "_quantum_storage_links";
    private static final int MAX_CORES_PER_NETWORK = 32;

    private final Map<UUID, NetworkRecord> networks = new HashMap<>();
    private final Map<Long, UUID> coreToNetwork = new HashMap<>();

    public static QuantumStorageLinks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(QuantumStorageLinks::load, QuantumStorageLinks::new, DATA_NAME);
    }

    public LinkResult toggleLink(ServerLevel level, BlockPos source, BlockPos target, ServerPlayer player) {
        BlockPos a = source.immutable();
        BlockPos b = target.immutable();
        if (a.equals(b)) {
            return new LinkResult(false, "Select a different Quantum Storage Core.");
        }
        if (!level.getBlockState(a).is(ModBlocks.QUANTUM_STORAGE_CORE.get())
                || !level.getBlockState(b).is(ModBlocks.QUANTUM_STORAGE_CORE.get())) {
            return new LinkResult(false, "Quantum links can only connect Quantum Storage Cores.");
        }

        cleanupMissing(level);
        UUID aNetwork = coreToNetwork.get(a.asLong());
        UUID bNetwork = coreToNetwork.get(b.asLong());

        // Clicking two members of the same network toggles the target back out.
        if (aNetwork != null && aNetwork.equals(bNetwork)) {
            NetworkRecord record = networks.get(aNetwork);
            if (record == null) {
                rebuildIndex();
                return new LinkResult(false, "That storage network could not be resolved.");
            }
            if (!canManage(record, player)) {
                return new LinkResult(false, "Only the network owner (or an operator) can unlink this core.");
            }
            record.cores.remove(b.asLong());
            coreToNetwork.remove(b.asLong());
            if (record.cores.size() <= 1) {
                dissolveNetwork(aNetwork);
            }
            setDirty();
            QuantumStorageNetwork.invalidateNetwork(level, a);
            QuantumStorageNetwork.invalidateNetwork(level, b);
            return new LinkResult(true, "Quantum Storage Core unlinked from the remote network.");
        }

        if (aNetwork == null && bNetwork == null) {
            UUID id = UUID.randomUUID();
            NetworkRecord record = new NetworkRecord(id, player.getUUID(), new HashSet<>());
            record.cores.add(a.asLong());
            record.cores.add(b.asLong());
            networks.put(id, record);
            coreToNetwork.put(a.asLong(), id);
            coreToNetwork.put(b.asLong(), id);
            setDirty();
            QuantumStorageNetwork.invalidateNetwork(level, a);
            QuantumStorageNetwork.invalidateNetwork(level, b);
            return new LinkResult(true, "Quantum Storage network created. Both cores now access the same storage.");
        }

        if (aNetwork != null && bNetwork == null) {
            return addCore(level, aNetwork, b, player);
        }
        if (aNetwork == null) {
            return addCore(level, bNetwork, a, player);
        }

        // Merge two existing networks.
        NetworkRecord first = networks.get(aNetwork);
        NetworkRecord second = networks.get(bNetwork);
        if (first == null || second == null) {
            rebuildIndex();
            return new LinkResult(false, "One of those storage networks could not be resolved.");
        }
        if (!canManage(first, player) || !canManage(second, player)) {
            return new LinkResult(false, "You must control both storage networks before merging them.");
        }
        if (first.cores.size() + second.cores.size() > MAX_CORES_PER_NETWORK) {
            return new LinkResult(false, "A Quantum Storage network can contain at most " + MAX_CORES_PER_NETWORK + " cores.");
        }
        for (long core : second.cores) {
            first.cores.add(core);
            coreToNetwork.put(core, first.id);
        }
        networks.remove(second.id);
        setDirty();
        QuantumStorageNetwork.invalidateAll(level);
        return new LinkResult(true, "Quantum Storage networks merged. " + first.cores.size() + " linked cores are now online.");
    }

    private LinkResult addCore(ServerLevel level, UUID networkId, BlockPos core, ServerPlayer player) {
        NetworkRecord record = networks.get(networkId);
        if (record == null) {
            rebuildIndex();
            return new LinkResult(false, "That storage network could not be resolved.");
        }
        if (!canManage(record, player)) {
            return new LinkResult(false, "Only the network owner (or an operator) can add remote terminals.");
        }
        if (record.cores.size() >= MAX_CORES_PER_NETWORK) {
            return new LinkResult(false, "A Quantum Storage network can contain at most " + MAX_CORES_PER_NETWORK + " cores.");
        }
        record.cores.add(core.asLong());
        coreToNetwork.put(core.asLong(), networkId);
        setDirty();
        QuantumStorageNetwork.invalidateAll(level);
        return new LinkResult(true, "Quantum Storage Core linked. Network now has " + record.cores.size() + " cores.");
    }

    public List<BlockPos> coresFor(ServerLevel level, BlockPos origin) {
        cleanupMissing(level);
        UUID networkId = coreToNetwork.get(origin.asLong());
        if (networkId == null) {
            return List.of(origin.immutable());
        }
        NetworkRecord record = networks.get(networkId);
        if (record == null) {
            coreToNetwork.remove(origin.asLong());
            return List.of(origin.immutable());
        }
        List<BlockPos> result = new ArrayList<>();
        for (long packed : record.cores) {
            BlockPos pos = BlockPos.of(packed);
            if (level.getBlockState(pos).is(ModBlocks.QUANTUM_STORAGE_CORE.get())) {
                result.add(pos.immutable());
            }
        }
        if (result.isEmpty()) {
            return List.of(origin.immutable());
        }
        result.sort((left, right) -> Long.compare(left.asLong(), right.asLong()));
        return List.copyOf(result);
    }

    public int linkedCoreCount(ServerLevel level, BlockPos origin) {
        return coresFor(level, origin).size();
    }

    public void removeCore(ServerLevel level, BlockPos core) {
        UUID networkId = coreToNetwork.remove(core.asLong());
        if (networkId == null) {
            return;
        }
        NetworkRecord record = networks.get(networkId);
        if (record != null) {
            record.cores.remove(core.asLong());
            if (record.cores.size() <= 1) {
                dissolveNetwork(networkId);
            }
        }
        setDirty();
        QuantumStorageNetwork.invalidateAll(level);
    }

    private boolean canManage(NetworkRecord record, ServerPlayer player) {
        return record.owner.equals(player.getUUID()) || player.hasPermissions(2);
    }

    private void dissolveNetwork(UUID networkId) {
        NetworkRecord record = networks.remove(networkId);
        if (record == null) {
            return;
        }
        for (long core : record.cores) {
            coreToNetwork.remove(core);
        }
    }

    private void cleanupMissing(ServerLevel level) {
        boolean changed = false;
        for (NetworkRecord record : new ArrayList<>(networks.values())) {
            int before = record.cores.size();
            record.cores.removeIf(packed -> !level.getBlockState(BlockPos.of(packed)).is(ModBlocks.QUANTUM_STORAGE_CORE.get()));
            changed |= before != record.cores.size();
            if (record.cores.size() <= 1) {
                dissolveNetwork(record.id);
                changed = true;
            }
        }
        if (changed) {
            rebuildIndex();
            setDirty();
        }
    }

    private void rebuildIndex() {
        coreToNetwork.clear();
        for (NetworkRecord record : networks.values()) {
            for (long core : record.cores) {
                coreToNetwork.put(core, record.id);
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (NetworkRecord record : networks.values()) {
            CompoundTag network = new CompoundTag();
            network.putUUID("Id", record.id);
            network.putUUID("Owner", record.owner);
            network.putLongArray("Cores", record.cores.stream().mapToLong(Long::longValue).toArray());
            list.add(network);
        }
        tag.put("Networks", list);
        return tag;
    }

    private static QuantumStorageLinks load(CompoundTag tag) {
        QuantumStorageLinks data = new QuantumStorageLinks();
        ListTag list = tag.getList("Networks", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag network = list.getCompound(i);
            if (!network.hasUUID("Id") || !network.hasUUID("Owner")) {
                continue;
            }
            UUID id = network.getUUID("Id");
            UUID owner = network.getUUID("Owner");
            Set<Long> cores = new HashSet<>();
            for (long core : network.getLongArray("Cores")) {
                cores.add(core);
            }
            if (!cores.isEmpty()) {
                data.networks.put(id, new NetworkRecord(id, owner, cores));
            }
        }
        data.rebuildIndex();
        return data;
    }

    public record LinkResult(boolean success, String message) {
    }

    private static final class NetworkRecord {
        private final UUID id;
        private final UUID owner;
        private final Set<Long> cores;

        private NetworkRecord(UUID id, UUID owner, Set<Long> cores) {
            this.id = id;
            this.owner = owner;
            this.cores = cores;
        }
    }
}
