# OurMagic 1.3.2 - Multiblock / Storage Network Refactor

## Ward Stone
- Ward Stone selection/collision shape is local to the individual block.
- Connected Ward Stone topology is resolved through `ConnectedBlockNetworkCache`.
- Network membership/master lookup is cached until a Ward Stone is placed or removed.
- Magic Flow consolidation happens once per topology revision instead of on every lookup.
- Existing Ward Core territory/module behavior remains owned by `WorldWards`.

## Magic Battery
- Battery selection/collision shape is local to the individual block.
- Connected battery topology is cached with the same 64-block logical cap used by the machine.
- The merged multiblock renderer uses the cached topology too.
- Energy consolidation happens once per topology revision rather than from every battery tick.
- Existing links are migrated to the newly selected master when networks merge or the master changes.

## Quantum Storage
- The Quantum Core remains a range-based storage network, not a touching-block multiblock.
- Nearby Crystal Drive Bay positions are cached per core.
- Placing/removing a drive bay invalidates only cached cores within range; placing/removing a core invalidates only that core.
- Drive contents are still read live, so installing/removing drives does not require topology invalidation.
- Repeated GUI refreshes, inserts, extracts, and summaries no longer rescan the full 17x17x17 area every call.

## Removed
- `MultiblockShapeHelper` has been removed. Machine topology is no longer inferred through a VoxelShape helper.
