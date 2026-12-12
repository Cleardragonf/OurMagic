package com.ourmagic.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Caches connected 6-direction block networks by level and block type.
 *
 * <p>The cache is topology-only: it answers which blocks belong to the same
 * connected machine and which member is the deterministic master. Blocks are
 * expected to invalidate the cache when they are placed or removed. This keeps
 * normal ticks and interactions from repeatedly flood-filling the world.</p>
 */
public final class ConnectedBlockNetworkCache {
    private static final AtomicLong NEXT_REVISION = new AtomicLong(1L);
    private static final Map<Level, Map<Block, CacheState>> LEVEL_CACHES = Collections.synchronizedMap(new WeakHashMap<>());

    private ConnectedBlockNetworkCache() {
    }

    public static Optional<ConnectedNetwork> resolve(Level level, BlockPos start, Block block, int maxBlocks, Comparator<BlockPos> masterOrder) {
        if (level == null || start == null || block == null || maxBlocks <= 0) {
            return Optional.empty();
        }
        if (!level.getBlockState(start).is(block)) {
            invalidateAround(level, start, block);
            return Optional.empty();
        }

        CacheState cache = cache(level, block);
        long startKey = start.asLong();
        ConnectedNetwork existing = cache.byMember.get(startKey);
        if (existing != null) {
            if (existing.contains(start) && level.getBlockState(existing.master()).is(block)) {
                return Optional.of(existing);
            }
            evict(cache, existing);
        }

        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        Set<Long> members = new HashSet<>();
        BlockPos master = start.immutable();
        queue.add(start.immutable());

        while (!queue.isEmpty() && members.size() < maxBlocks) {
            BlockPos pos = queue.removeFirst();
            long key = pos.asLong();
            if (!visited.add(key) || !level.getBlockState(pos).is(block)) {
                continue;
            }

            members.add(key);
            if (masterOrder.compare(pos, master) < 0) {
                master = pos.immutable();
            }

            for (Direction direction : Direction.values()) {
                BlockPos neighbor = pos.relative(direction);
                if (!visited.contains(neighbor.asLong()) && level.getBlockState(neighbor).is(block)) {
                    queue.add(neighbor.immutable());
                }
            }
        }

        ConnectedNetwork resolved = new ConnectedNetwork(master.immutable(), Set.copyOf(members), NEXT_REVISION.getAndIncrement());
        for (long member : resolved.members()) {
            ConnectedNetwork displaced = cache.byMember.put(member, resolved);
            if (displaced != null && displaced != resolved) {
                evict(cache, displaced);
                cache.byMember.put(member, resolved);
            }
        }
        return Optional.of(resolved);
    }

    /**
     * Invalidates any cached network touching the changed position or one of
     * its six direct neighbors. This handles both network merges (placement)
     * and splits (removal) without rescanning immediately.
     */
    public static void invalidateAround(Level level, BlockPos changedPos, Block block) {
        if (level == null || changedPos == null || block == null) {
            return;
        }
        Map<Block, CacheState> byBlock = LEVEL_CACHES.get(level);
        if (byBlock == null) {
            return;
        }
        CacheState cache = byBlock.get(block);
        if (cache == null) {
            return;
        }

        Set<ConnectedNetwork> impacted = Collections.newSetFromMap(new IdentityHashMap<>());
        ConnectedNetwork atChanged = cache.byMember.get(changedPos.asLong());
        if (atChanged != null) {
            impacted.add(atChanged);
        }
        for (Direction direction : Direction.values()) {
            ConnectedNetwork neighbor = cache.byMember.get(changedPos.relative(direction).asLong());
            if (neighbor != null) {
                impacted.add(neighbor);
            }
        }
        for (ConnectedNetwork network : impacted) {
            evict(cache, network);
        }
    }

    public static void invalidateLevel(Level level) {
        if (level != null) {
            LEVEL_CACHES.remove(level);
        }
    }

    private static CacheState cache(Level level, Block block) {
        Map<Block, CacheState> byBlock = LEVEL_CACHES.computeIfAbsent(level, ignored -> new HashMap<>());
        return byBlock.computeIfAbsent(block, ignored -> new CacheState());
    }

    private static void evict(CacheState cache, ConnectedNetwork network) {
        for (long member : network.members()) {
            cache.byMember.remove(member, network);
        }
    }

    private static final class CacheState {
        private final Map<Long, ConnectedNetwork> byMember = new HashMap<>();
    }

    public record ConnectedNetwork(BlockPos master, Set<Long> members, long revision) {
        public int size() {
            return members.size();
        }

        public boolean contains(BlockPos pos) {
            return members.contains(pos.asLong());
        }
    }
}
