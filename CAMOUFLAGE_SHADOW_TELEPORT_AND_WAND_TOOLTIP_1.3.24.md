# Camouflage shadow, Teleport concealment, and Wand tooltip fix - 1.3.24

This pass closes three client-visibility/UI issues discovered after the manual Camouflage Ward redesign.

## Ward multiblock ground shadow

Camouflage-hidden Ward Stones already suppressed their model, emitted light, skylight blocking, visual shape, and occlusion shape. Minecraft ambient-occlusion shading is calculated separately, however, and the Ward Stone's logical full collision footprint could still darken the terrain underneath a hidden multiblock.

A hidden Ward Stone now reports full shade brightness (`1.0F`) to the outside client. This makes the hidden logical block shade like air while preserving server state, collision, Ward Core logic, and block-entity synchronization.

Because server-provided skylight can still retain a footprint from the real multiblock, the Ward renderer also draws a paper-thin client-only copy of the **actual supporting terrain** under each bottom-layer hidden Ward Stone, but lights that copy from the nearest uncovered ground around the multiblock. This corrects the dark footprint without changing any server block. Upper stacked Ward Stones never get a fake floor surface.

## Teleport Portal concealment

Teleport Portal use has two visual systems: normal particle bursts and a custom block-entity lightning/ring/beam renderer. ParticleEngine suppression alone cannot hide the latter.

The Teleport Portal block-entity renderer now aborts when the selected portal position is camouflage-hidden from the current camera. The source/destination portal particle bursts are also sent per-player and withheld from outside observers when the relevant portal lies inside an active Camouflage territory. The existing client particle filter remains as a general fallback.

Players inside the Camouflage Ward continue seeing the portal effects normally.

## Wand spell-list tooltip positioning

The responsive Wand screen performs hover detection in design coordinates but Minecraft positions/clamps tooltips in raw logical-screen coordinates. Tooltips were still being drawn inside the scaled pose using design mouse coordinates, causing offset tooltips over the left spell list at non-1:1 GUI scales.

The Wand now renders its responsive contents in design space, pops the responsive pose, and then renders the tooltip at the raw mouse position. Scroll/hover interaction remains in design coordinates.
