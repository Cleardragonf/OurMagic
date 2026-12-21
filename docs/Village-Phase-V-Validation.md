# Village Phase V-A.15–V-A.20 validation

Target branch: Village_Development. No workflows or branch merges are required.

## Automated policy validation

From a Java 17 development checkout (not a Forge launch):

```sh
mkdir -p build/phase-v-policy
javac --release 17 -d build/phase-v-policy src/main/java/com/ourmagic/magic/village/VillagePhaseVPolicy.java src/test/java/com/ourmagic/magic/village/VillagePhaseVPolicyTest.java
java -cp build/phase-v-policy com.ourmagic.magic.village.VillagePhaseVPolicyTest
./gradlew compileJava
```

The policy test has 311 assertions: population thresholds, saturation, fairness over 100 turns and directional zoning. It is a standalone main, not an automatically discovered JUnit test. Full Forge compilation and in-world behavior must be validated locally.

## In-world regression matrix

Use a disposable copy of a village world, with normal mob griefing enabled. Start with adult villagers, a builder and actual wood/stone supplies from authorized gathering sites or existing settlement stock. Observe over multiple census intervals (200 server ticks per census; only two settlements sampled at a time).

| Area | Procedure | Expected |
|---|---|---|
| Roads | Grow a village with multiple completed houses; leave a clear route and shallow water. | Builder walks to each work cell; paths, gravel, paving and shallow wood bridges appear incrementally. No teleports or forced chunk loads. |
| Infrastructure resources | Exhaust stone and wood, then provide authorized resources. | Paid work waits until stock is sufficient. Dirt path earthwork costs no added material. |
| Lighting | Leave safe grass shoulders beside streets; watch at night. | Physical post and lantern construction. At 41+ population, owned lanterns may become arcane lamps within a village ward with spare energy; outside the ward ordinary lamps remain. |
| Walls | Increase population from 8 to 9 and then 29; supply stone. | First ring starts at radius 12, later larger ring starts; actual building footprint can increase that radius. Old rings remain. Obstacles are not demolished; inspect gaps rather than assuming an enclosed village. |
| Gates | Walk villagers/guards close to completed gates; approach with a hostile; test redstone. | A nearby villager/guard opens a safe unpowered gate; hostile presence closes it when the opening is clear. Redstone-powered gate retains its normal behavior. |
| Barracks | Reach 9 then 21 population; supply materials and leave enough flat land. | Managed barracks constructed, registered on completion, guards consume 4 wood and 8 stone per recruited slot. Legacy barracks and their existing guards remain intact. |
| Patrols | Watch all four guard types near built roads; trigger hostile encounter. | Reachable road/gate patrols when idle, combat interrupts patrol. Unreachable routes skipped. |
| Districts | Build enough houses and workshops; grow to 12, 21, 41. | West residential, east commerce, south farming, north magic preferred; blocked zones fall back to another safe site. Irrigated crop plots, ward plazas and towers constructed. |
| Ownership | Manually break or place blocks in a pending road or wall plan; reload. | Affected plan cancels, edited position is vetoed rather than repaired automatically. Existing historical player edits are not identifiable from block state alone. |
| Safety | Disable mob griefing, trigger raid, block worker route, unload nearby chunks. | New physical construction stops or waits; stale/unreachable work re-plans. No player interaction is required in a clear supplied district. |
| Persistence | Save/reload during road and barracks construction. | Pending tasks, completed cells, stock and roster retain state; completed managed barracks reconcile without duplicate slots. |
| Phase V-A.14 | Renovate an occupied house, verify temporary HOME assignment, clearance, return. | Infrastructure must not interfere with active renovation or normal resident lifecycle. |
| Scarcity | Test a plains village without exposed authorized stone. | Existing resource authorization still applies; no arbitrary quarry excavation or free stone. Construction can pause when authorized supplies run out. |

## Design choices and limits

- Districts are directional preferences, not a zoning UI or hard boundaries. Roads use a bounded four-neighbor search, shallow bridges, and limited later-route shoulders; no terrain flattening or deep-water bridges.
- The ward plaza is decorative civic infrastructure, not a newly claimed ward. Arcane lamps use a one-time village ward debit, not continuous fuel. Guard towers are physical structures, not separate staffed guard rosters.
- Crops are vanilla starter wheat on irrigated farmland; food harvesting and storage are existing vanilla mechanisms, not a new food economy.
- Perimeter construction is opportunistic and gaps can remain around terrain or player structures. Old walls are retained. There is no automatic demolition.
- Construction resources are the existing settlement stock units. New paid guard slots share population capacity with nearby legacy rosters; legacy spawning behavior is preserved. No free resource generation is added.
- Full runtime validation is required: pathfinding, placement survival, NBT migration, ward energy, guard combat interactions, reload recovery and play balance remain unverified in Forge.
