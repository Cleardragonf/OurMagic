# Village guardian acceptance tests

Target: Minecraft 1.20.1, Forge 47.4.1, Java 17. Use a disposable creative world with cheats. No tests below are marked passed until observed.

## Build
Run `bash gradlew --no-daemon build` (Windows: `gradlew.bat build`), then `gradlew runClient`. Verify registry startup and no missing textures. Build and gameplay verification are performed locally; no GitHub Actions workflow is required.

## Manual tests
| ID | Procedure | Expected |
|---|---|---|
| G01 | Summon each of ourmagic:runic_sentinel, ourmagic:spellwarden, ourmagic:arcane_ranger, ourmagic:runic_golem using /summon | All render, walk and persist |
| G02 | Spawn a zombie near Sentinel in a separate enclosure | Sword attacks and shield raise/lower; verify actual frontal damage reduction |
| G03 | Spawn a zombie 10 blocks from Ranger | Bow draw, strafe, release; no shot through intervening villager; verify obstacle cancellation |
| G04 | Injure a villager by at least 6 HP near Spellwarden, then spawn a zombie separately | Healing and offensive poses distinct; healing restores health; attack particles |
| G05 | Spawn several zombies near Golem | Heavy gait, slam windup, hostile-only area damage and impact ring |
| G06 | Inspect all four in darkness and during combat | Only intended mask pixels fullbright; core pulses; no UV artifacts |
| G07 | On a flat cleared site run /ourmagic village building guardian_barracks ~ ~1 ~; remain within 48 blocks | Up to four distinct roster guardians, no duplicates |
| G08 | Place shrine using /ourmagic village shrine ~ ~1 ~ in a separate clear site; arrange barracks and guards inside its coverage without overlap | Ward modules initialize; energy replenishes; empowered arrows consume energy, reserve respected |
| G09 | Save/reload and unload/reload barracks chunks | Existing guardians retained, no duplicate roster spawns |
| G10 | Kill a roster guardian; remain nearby for 24000 game ticks | Replacement after cooldown if spawn space clear |
| G11 | Place villagers and players around hostile encounters | No deliberate friendly targeting; check projectile collateral damage separately |
| G12 | Generate new villages in each supported biome | Record natural building placement frequency and terrain failures |

| G13 | Spawn a zombie inside Golem melee range, observe a successful hit and vertical trajectory | Zombie gains visible upward velocity; villagers and players remain unharmed by the attack |
| G14 | With a registered barracks and four guards, run /data get entity on a guard to record UUID, then remove it with a command that discards rather than kills; remain near barracks 24000 ticks | Only discarded slot repopulates after cooldown; no duplicate roster guard |
| G15 | Reload the world or unload and reload its barracks chunk without killing guardians | Existing slots stay registered; no replacement guardians appear from ordinary chunk unload |

| G16 | Explore newly generated villages on flat terrain; load a five-by-five chunk area around the village start and wait at least 100 ticks | At most one shrine placement attempt per start; suitable sites gain a shrine and four linked perimeter stones |
| G17 | Explore villages on steep terrain, near water or existing buildings | Unsafe footprints are skipped; no buildings or paths are overwritten |
| G18 | Save/reload before surrounding chunks are loaded, then explore the area | Pending candidate survives reload; completed candidates do not generate again |
| G19 | Inspect a naturally placed shrine after several minutes | Energy recharges and sanctuary/weakening modules initialize when mana requirements are met |
| G20 | Use the original manual shrine command on a clear supported site | Original command behavior remains unchanged |

Record actual result, pass/fail, screenshots and latest.log excerpts for each case. Natural shrine generation is implemented as a conservative post-generation pass and requires in-game verification. Golem upward knockback and discard-based roster removal recovery are implemented but require in-game verification.
